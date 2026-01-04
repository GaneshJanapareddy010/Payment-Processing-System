package com.payment.processor.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.payment.processor.dto.*;
import com.payment.processor.entity.Order;
import com.payment.processor.entity.OrderStatus;
import com.payment.processor.entity.Transaction;
import com.payment.processor.entity.TransactionStatus;
import com.payment.processor.entity.TransactionType;
import com.payment.processor.exception.InvalidTransactionStateException;
import com.payment.processor.exception.ValidationException;
import com.payment.processor.integration.AuthorizeNetClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {
    
    private final OrderService orderService;
    private final TransactionService transactionService;
    private final AuthorizeNetClient authorizeNetClient;
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    @Transactional
    public PaymentResponse purchase(PaymentRequest request, String customerId) {
        log.info("Processing purchase for customer: {}", customerId);
        
        // Create order
        Order order = orderService.createOrder(customerId, request.getAmount(), request.getCurrency());
        
        // Create transaction
        String paymentMethodJson = serializePaymentMethod(request);
        Transaction transaction = transactionService.createTransaction(
                order, TransactionType.PURCHASE, request.getAmount(), 
                request.getCurrency(), paymentMethodJson);
        
        try {
            // Call Authorize.Net
            AuthorizeNetClient.GatewayResponse gatewayResponse = 
                    authorizeNetClient.createPurchaseTransaction(request);
            
            // Update transaction and order
            transactionService.updateTransactionStatus(
                    transaction.getId(), 
                    TransactionStatus.COMPLETED,
                    gatewayResponse.getTransactionId(),
                    null,
                    null
            );
            
            orderService.updateOrderStatus(order.getId(), OrderStatus.COMPLETED);
            
            return buildPaymentResponse(transaction.getId(), order.getId(), 
                    order.getOrderNumber(), gatewayResponse.getTransactionId(),
                    TransactionStatus.COMPLETED, OrderStatus.COMPLETED,
                    request.getAmount(), request.getCurrency(), 
                    gatewayResponse.getMessage());
            
        } catch (Exception e) {
            log.error("Purchase failed: {}", e.getMessage(), e);
            transactionService.updateTransactionStatus(
                    transaction.getId(),
                    TransactionStatus.FAILED,
                    null,
                    e instanceof com.payment.processor.exception.PaymentGatewayException 
                            ? ((com.payment.processor.exception.PaymentGatewayException) e).getErrorCode()
                            : "UNKNOWN",
                    e.getMessage()
            );
            orderService.updateOrderStatus(order.getId(), OrderStatus.FAILED);
            throw e;
        }
    }
    
    @Transactional
    public PaymentResponse authorize(PaymentRequest request, String customerId) {
        log.info("Processing authorization for customer: {}", customerId);
        
        // Create order
        Order order = orderService.createOrder(customerId, request.getAmount(), request.getCurrency());
        
        // Create transaction
        String paymentMethodJson = serializePaymentMethod(request);
        Transaction transaction = transactionService.createTransaction(
                order, TransactionType.AUTHORIZE, request.getAmount(),
                request.getCurrency(), paymentMethodJson);
        
        try {
            // Call Authorize.Net
            AuthorizeNetClient.GatewayResponse gatewayResponse = 
                    authorizeNetClient.createAuthorizeTransaction(request);
            
            // Update transaction and order
            transactionService.updateTransactionStatus(
                    transaction.getId(),
                    TransactionStatus.AUTHORIZED,
                    gatewayResponse.getTransactionId(),
                    null,
                    null
            );
            
            orderService.updateOrderStatus(order.getId(), OrderStatus.AUTHORIZED);
            
            return buildPaymentResponse(transaction.getId(), order.getId(),
                    order.getOrderNumber(), gatewayResponse.getTransactionId(),
                    TransactionStatus.AUTHORIZED, OrderStatus.AUTHORIZED,
                    request.getAmount(), request.getCurrency(),
                    gatewayResponse.getMessage());
            
        } catch (Exception e) {
            log.error("Authorization failed: {}", e.getMessage(), e);
            transactionService.updateTransactionStatus(
                    transaction.getId(),
                    TransactionStatus.FAILED,
                    null,
                    e instanceof com.payment.processor.exception.PaymentGatewayException 
                            ? ((com.payment.processor.exception.PaymentGatewayException) e).getErrorCode()
                            : "UNKNOWN",
                    e.getMessage()
            );
            orderService.updateOrderStatus(order.getId(), OrderStatus.FAILED);
            throw e;
        }
    }
    
    @Transactional
    public PaymentResponse capture(CaptureRequest request, String customerId) {
        log.info("Processing capture for transaction: {}", request.getTransactionId());
        
        // Get original authorize transaction
        Transaction originalTransaction = transactionService.getTransactionById(request.getTransactionId());
        
        // Validate state
        if (originalTransaction.getTransactionType() != TransactionType.AUTHORIZE) {
            throw new InvalidTransactionStateException(
                    "Only AUTHORIZE transactions can be captured. Transaction type: " 
                    + originalTransaction.getTransactionType());
        }
        
        if (originalTransaction.getStatus() != TransactionStatus.AUTHORIZED) {
            throw new InvalidTransactionStateException(
                    "Transaction must be in AUTHORIZED state to capture. Current status: " 
                    + originalTransaction.getStatus());
        }
        
        Order order = originalTransaction.getOrder();
        if (order.getStatus() != OrderStatus.AUTHORIZED) {
            throw new InvalidTransactionStateException(
                    "Order must be in AUTHORIZED state to capture. Current status: " + order.getStatus());
        }
        
        // Create capture transaction
        Transaction captureTransaction = transactionService.createLinkedTransaction(
                order, TransactionType.CAPTURE, originalTransaction.getAmount(),
                request.getCurrency(), originalTransaction);
        
        try {
            // Call Authorize.Net
            AuthorizeNetClient.GatewayResponse gatewayResponse = 
                    authorizeNetClient.createCaptureTransaction(
                            originalTransaction.getGatewayTransactionId(),
                            originalTransaction.getAmount());
            
            // Update transactions and order
            transactionService.updateTransactionStatus(
                    originalTransaction.getId(),
                    TransactionStatus.CAPTURED,
                    null,
                    null,
                    null
            );
            
            transactionService.updateTransactionStatus(
                    captureTransaction.getId(),
                    TransactionStatus.COMPLETED,
                    gatewayResponse.getTransactionId(),
                    null,
                    null
            );
            
            orderService.updateOrderStatus(order.getId(), OrderStatus.COMPLETED);
            
            return buildPaymentResponse(captureTransaction.getId(), order.getId(),
                    order.getOrderNumber(), gatewayResponse.getTransactionId(),
                    TransactionStatus.COMPLETED, OrderStatus.COMPLETED,
                    originalTransaction.getAmount(), request.getCurrency(),
                    gatewayResponse.getMessage());
            
        } catch (Exception e) {
            log.error("Capture failed: {}", e.getMessage(), e);
            transactionService.updateTransactionStatus(
                    captureTransaction.getId(),
                    TransactionStatus.FAILED,
                    null,
                    e instanceof com.payment.processor.exception.PaymentGatewayException 
                            ? ((com.payment.processor.exception.PaymentGatewayException) e).getErrorCode()
                            : "UNKNOWN",
                    e.getMessage()
            );
            throw e;
        }
    }
    
    @Transactional
    public PaymentResponse cancel(CancelRequest request, String customerId) {
        log.info("Processing cancel for transaction: {}", request.getTransactionId());
        
        // Get original authorize transaction
        Transaction originalTransaction = transactionService.getTransactionById(request.getTransactionId());
        
        // Validate state
        if (originalTransaction.getTransactionType() != TransactionType.AUTHORIZE) {
            throw new InvalidTransactionStateException(
                    "Only AUTHORIZE transactions can be cancelled. Transaction type: " 
                    + originalTransaction.getTransactionType());
        }
        
        if (originalTransaction.getStatus() != TransactionStatus.AUTHORIZED) {
            throw new InvalidTransactionStateException(
                    "Transaction must be in AUTHORIZED state to cancel. Current status: " 
                    + originalTransaction.getStatus());
        }
        
        Order order = originalTransaction.getOrder();
        if (order.getStatus() != OrderStatus.AUTHORIZED) {
            throw new InvalidTransactionStateException(
                    "Order must be in AUTHORIZED state to cancel. Current status: " + order.getStatus());
        }
        
        // Create cancel transaction
        Transaction cancelTransaction = transactionService.createLinkedTransaction(
                order, TransactionType.CANCEL, originalTransaction.getAmount(),
                originalTransaction.getCurrency(), originalTransaction);
        
        try {
            // Call Authorize.Net
            AuthorizeNetClient.GatewayResponse gatewayResponse = 
                    authorizeNetClient.createVoidTransaction(
                            originalTransaction.getGatewayTransactionId());
            
            // Update transactions and order
            transactionService.updateTransactionStatus(
                    originalTransaction.getId(),
                    TransactionStatus.CANCELLED,
                    null,
                    null,
                    null
            );
            
            transactionService.updateTransactionStatus(
                    cancelTransaction.getId(),
                    TransactionStatus.COMPLETED,
                    gatewayResponse.getTransactionId(),
                    null,
                    null
            );
            
            orderService.updateOrderStatus(order.getId(), OrderStatus.CANCELLED);
            
            return buildPaymentResponse(cancelTransaction.getId(), order.getId(),
                    order.getOrderNumber(), gatewayResponse.getTransactionId(),
                    TransactionStatus.COMPLETED, OrderStatus.CANCELLED,
                    originalTransaction.getAmount(), originalTransaction.getCurrency(),
                    gatewayResponse.getMessage());
            
        } catch (Exception e) {
            log.error("Cancel failed: {}", e.getMessage(), e);
            transactionService.updateTransactionStatus(
                    cancelTransaction.getId(),
                    TransactionStatus.FAILED,
                    null,
                    e instanceof com.payment.processor.exception.PaymentGatewayException 
                            ? ((com.payment.processor.exception.PaymentGatewayException) e).getErrorCode()
                            : "UNKNOWN",
                    e.getMessage()
            );
            throw e;
        }
    }
    
    @Transactional
    public PaymentResponse refund(RefundRequest request, String customerId) {
        log.info("Processing refund for transaction: {}", request.getTransactionId());
        
        // Get original transaction (must be PURCHASE or CAPTURE)
        Transaction originalTransaction = transactionService.getTransactionById(request.getTransactionId());
        
        // Validate transaction type
        if (originalTransaction.getTransactionType() != TransactionType.PURCHASE 
                && originalTransaction.getTransactionType() != TransactionType.CAPTURE) {
            throw new InvalidTransactionStateException(
                    "Only PURCHASE or CAPTURE transactions can be refunded. Transaction type: " 
                    + originalTransaction.getTransactionType());
        }
        
        // Validate transaction status
        if (originalTransaction.getStatus() != TransactionStatus.COMPLETED 
                && originalTransaction.getStatus() != TransactionStatus.CAPTURED) {
            throw new InvalidTransactionStateException(
                    "Transaction must be COMPLETED or CAPTURED to refund. Current status: " 
                    + originalTransaction.getStatus());
        }
        
        Order order = originalTransaction.getOrder();
        if (order.getStatus() != OrderStatus.COMPLETED) {
            throw new InvalidTransactionStateException(
                    "Order must be in COMPLETED state to refund. Current status: " + order.getStatus());
        }
        
        // Determine refund amount and currency
        BigDecimal refundAmount = request.getAmount();
        if (refundAmount == null) {
            refundAmount = originalTransaction.getAmount();
        } else {
            if (refundAmount.compareTo(originalTransaction.getAmount()) > 0) {
                throw new ValidationException(
                        "Refund amount cannot exceed original transaction amount. " +
                        "Original: " + originalTransaction.getAmount() + ", Refund: " + refundAmount);
            }
            BigDecimal totalRefunded = transactionService.getTotalRefundedAmount(order.getId());
            if (totalRefunded.add(refundAmount).compareTo(originalTransaction.getAmount()) > 0) {
                throw new ValidationException(
                        "Total refund amount cannot exceed original transaction amount. " +
                        "Original: " + originalTransaction.getAmount() + 
                        ", Already refunded: " + totalRefunded + 
                        ", Requested: " + refundAmount);
            }
        }
        String refundCurrency = originalTransaction.getCurrency() != null
                ? originalTransaction.getCurrency()
                : "USD";

        // Get payment method from original transaction for refund
        PaymentRequest paymentRequest = resolvePaymentMethod(originalTransaction);
        if (paymentRequest == null || paymentRequest.getCardNumber() == null) {
            throw new ValidationException("Payment method information not available for refund");
        }
        
        // Create refund transaction
        Transaction refundTransaction = transactionService.createLinkedTransaction(
                order, TransactionType.REFUND, refundAmount,
                refundCurrency, originalTransaction);

        try {
            // Call Authorize.Net
            AuthorizeNetClient.GatewayResponse gatewayResponse = 
                    authorizeNetClient.createRefundTransaction(
                            originalTransaction.getGatewayTransactionId(),
                            refundAmount,
                            paymentRequest.getCardNumber(),
                            paymentRequest.getExpirationDate(),
                            refundCurrency);

            // Update transaction
            transactionService.updateTransactionStatus(
                    refundTransaction.getId(),
                    TransactionStatus.COMPLETED,
                    gatewayResponse.getTransactionId(),
                    null,
                    null
            );
            
            // Update order status based on refund amount
            BigDecimal totalRefunded = transactionService.getTotalRefundedAmount(order.getId());
            BigDecimal cumulativeRefunded = totalRefunded.add(refundAmount);
            OrderStatus newOrderStatus = cumulativeRefunded.compareTo(originalTransaction.getAmount()) >= 0
                    ? OrderStatus.REFUNDED
                    : OrderStatus.PARTIALLY_REFUNDED;
            orderService.updateOrderStatus(order.getId(), newOrderStatus);
            
            return buildPaymentResponse(refundTransaction.getId(), order.getId(),
                    order.getOrderNumber(), gatewayResponse.getTransactionId(),
                    TransactionStatus.COMPLETED, newOrderStatus,
                    refundAmount, refundCurrency,
                    gatewayResponse.getMessage());
            
        } catch (Exception e) {
            log.error("Refund failed: {}", e.getMessage(), e);
            transactionService.updateTransactionStatus(
                    refundTransaction.getId(),
                    TransactionStatus.FAILED,
                    null,
                    e instanceof com.payment.processor.exception.PaymentGatewayException 
                            ? ((com.payment.processor.exception.PaymentGatewayException) e).getErrorCode()
                            : "UNKNOWN",
                    e.getMessage()
            );
            throw e;
        }
    }
    
    private String serializePaymentMethod(PaymentRequest request) {
        try {
            Map<String, String> paymentMethod = new HashMap<>();
            // Store full card number for refund purposes (should be encrypted in production)
            paymentMethod.put("cardNumber", request.getCardNumber());
            paymentMethod.put("expirationDate", request.getExpirationDate());
            paymentMethod.put("cardholderName", request.getCardholderName());
            return objectMapper.writeValueAsString(paymentMethod);
        } catch (Exception e) {
            log.warn("Failed to serialize payment method: {}", e.getMessage());
            return null;
        }
    }
    
    private PaymentRequest deserializePaymentMethod(String paymentMethodJson) {
        try {
            if (paymentMethodJson == null) {
                return null;
            }
            @SuppressWarnings("unchecked")
            Map<String, String> paymentMethod = (Map<String, String>) objectMapper.readValue(paymentMethodJson, Map.class);
            PaymentRequest request = new PaymentRequest();
            request.setCardNumber(paymentMethod.get("cardNumber"));
            request.setExpirationDate(paymentMethod.get("expirationDate"));
            request.setCardholderName(paymentMethod.get("cardholderName"));
            return request;
        } catch (Exception e) {
            log.warn("Failed to deserialize payment method: {}", e.getMessage());
            return null;
        }
    }
    
    private String maskCardNumber(String cardNumber) {
        if (cardNumber == null || cardNumber.length() < 4) {
            return cardNumber;
        }
        return "****" + cardNumber.substring(cardNumber.length() - 4);
    }
    
    private PaymentResponse buildPaymentResponse(UUID transactionId, UUID orderId, String orderNumber,
                                                String gatewayTransactionId, TransactionStatus status,
                                                OrderStatus orderStatus, BigDecimal amount, 
                                                String currency, String message) {
        return PaymentResponse.builder()
                .transactionId(transactionId)
                .orderId(orderId)
                .orderNumber(orderNumber)
                .gatewayTransactionId(gatewayTransactionId)
                .status(status)
                .orderStatus(orderStatus)
                .amount(amount)
                .currency(currency)
                .message(message)
                .timestamp(java.time.LocalDateTime.now())
                .build();
    }

    /**
     * Resolve payment method by walking the original transaction chain (capture links back to authorize/purchase).
     */
    private PaymentRequest resolvePaymentMethod(Transaction transaction) {
        Transaction cursor = transaction;
        while (cursor != null) {
            PaymentRequest pr = deserializePaymentMethod(cursor.getPaymentMethod());
            if (pr != null && pr.getCardNumber() != null) {
                return pr;
            }
            cursor = cursor.getOriginalTransaction();
        }
        return null;
    }
}

