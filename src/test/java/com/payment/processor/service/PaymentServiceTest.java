package com.payment.processor.service;

import com.payment.processor.dto.*;
import com.payment.processor.entity.*;
import com.payment.processor.exception.InvalidTransactionStateException;
import com.payment.processor.exception.TransactionNotFoundException;
import com.payment.processor.exception.ValidationException;
import com.payment.processor.integration.AuthorizeNetClient;
import com.payment.processor.repository.OrderRepository;
import com.payment.processor.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {
    
    @Mock
    private OrderService orderService;
    
    @Mock
    private TransactionService transactionService;
    
    @Mock
    private AuthorizeNetClient authorizeNetClient;
    
    @Mock
    private TransactionRepository transactionRepository;
    
    @InjectMocks
    private PaymentService paymentService;
    
    private PaymentRequest paymentRequest;
    private Order order;
    private Transaction transaction;
    private String customerId;
    
    @BeforeEach
    void setUp() {
        customerId = "customer123";
        
        paymentRequest = new PaymentRequest();
        paymentRequest.setAmount(new BigDecimal("100.00"));
        paymentRequest.setCurrency("USD");
        paymentRequest.setCardNumber("4111111111111111");
        paymentRequest.setExpirationDate("12/25");
        paymentRequest.setCvv("123");
        paymentRequest.setCardholderName("John Doe");
        
        order = Order.builder()
                .id(UUID.randomUUID())
                .orderNumber("ORD-123")
                .customerId(customerId)
                .totalAmount(new BigDecimal("100.00"))
                .currency("USD")
                .status(OrderStatus.PENDING)
                .build();
        
        transaction = Transaction.builder()
                .id(UUID.randomUUID())
                .order(order)
                .transactionType(TransactionType.AUTHORIZE)
                .status(TransactionStatus.AUTHORIZED)
                .amount(new BigDecimal("100.00"))
                .currency("USD")
                .gatewayTransactionId("gateway-123")
                .paymentMethod("{\"cardNumber\":\"4111111111111111\",\"expirationDate\":\"12/25\",\"cardholderName\":\"John Doe\"}")
                .build();
    }
    
    @Test
    void testPurchase_Success() {
        // Arrange
        when(orderService.createOrder(anyString(), any(), anyString())).thenReturn(order);
        when(transactionService.createTransaction(any(), any(), any(), anyString(), anyString()))
                .thenReturn(transaction);
        
        AuthorizeNetClient.GatewayResponse gatewayResponse = 
                AuthorizeNetClient.GatewayResponse.builder()
                        .success(true)
                        .transactionId("gateway-123")
                        .message("Transaction approved")
                        .build();
        when(authorizeNetClient.createPurchaseTransaction(any())).thenReturn(gatewayResponse);
        
        // Act
        PaymentResponse response = paymentService.purchase(paymentRequest, customerId);
        
        // Assert
        assertNotNull(response);
        assertEquals(TransactionStatus.COMPLETED, response.getStatus());
        assertEquals(OrderStatus.COMPLETED, response.getOrderStatus());
        verify(transactionService).updateTransactionStatus(
                eq(transaction.getId()), 
                eq(TransactionStatus.COMPLETED),
                eq("gateway-123"),
                isNull(),
                isNull()
        );
        verify(orderService).updateOrderStatus(order.getId(), OrderStatus.COMPLETED);
    }
    
    @Test
    void testAuthorize_Success() {
        // Arrange
        when(orderService.createOrder(anyString(), any(), anyString())).thenReturn(order);
        when(transactionService.createTransaction(any(), any(), any(), anyString(), anyString()))
                .thenReturn(transaction);
        
        AuthorizeNetClient.GatewayResponse gatewayResponse = 
                AuthorizeNetClient.GatewayResponse.builder()
                        .success(true)
                        .transactionId("gateway-123")
                        .message("Transaction approved")
                        .build();
        when(authorizeNetClient.createAuthorizeTransaction(any())).thenReturn(gatewayResponse);
        
        // Act
        PaymentResponse response = paymentService.authorize(paymentRequest, customerId);
        
        // Assert
        assertNotNull(response);
        assertEquals(TransactionStatus.AUTHORIZED, response.getStatus());
        assertEquals(OrderStatus.AUTHORIZED, response.getOrderStatus());
        verify(transactionService).updateTransactionStatus(
                eq(transaction.getId()), 
                eq(TransactionStatus.AUTHORIZED),
                eq("gateway-123"),
                isNull(),
                isNull()
        );
        verify(orderService).updateOrderStatus(order.getId(), OrderStatus.AUTHORIZED);
    }
    
    @Test
    void testCapture_Success() {
        // Arrange
        order.setStatus(OrderStatus.AUTHORIZED);
        CaptureRequest captureRequest = new CaptureRequest();
        captureRequest.setTransactionId(transaction.getId());
        captureRequest.setCurrency("USD");
        
        Transaction captureTransaction = Transaction.builder()
                .id(UUID.randomUUID())
                .order(order)
                .transactionType(TransactionType.CAPTURE)
                .status(TransactionStatus.PENDING)
                .amount(new BigDecimal("100.00"))
                .originalTransaction(transaction)
                .build();
        
        when(transactionService.getTransactionById(transaction.getId())).thenReturn(transaction);
        when(transactionService.createLinkedTransaction(any(), any(), any(), anyString(), any()))
                .thenReturn(captureTransaction);
        
        AuthorizeNetClient.GatewayResponse gatewayResponse = 
                AuthorizeNetClient.GatewayResponse.builder()
                        .success(true)
                        .transactionId("gateway-capture-123")
                        .message("Capture successful")
                        .build();
        when(authorizeNetClient.createCaptureTransaction(anyString(), any())).thenReturn(gatewayResponse);
        
        // Act
        PaymentResponse response = paymentService.capture(captureRequest, customerId);
        
        // Assert
        assertNotNull(response);
        assertEquals(TransactionStatus.COMPLETED, response.getStatus());
        verify(transactionService).updateTransactionStatus(
                eq(transaction.getId()), 
                eq(TransactionStatus.CAPTURED),
                isNull(),
                isNull(),
                isNull()
        );
        verify(orderService).updateOrderStatus(order.getId(), OrderStatus.COMPLETED);
    }
    
    @Test
    void testCapture_InvalidTransactionType() {
        // Arrange
        transaction.setTransactionType(TransactionType.PURCHASE);
        CaptureRequest captureRequest = new CaptureRequest();
        captureRequest.setTransactionId(transaction.getId());
        
        when(transactionService.getTransactionById(transaction.getId())).thenReturn(transaction);
        
        // Act & Assert
        assertThrows(InvalidTransactionStateException.class, 
                () -> paymentService.capture(captureRequest, customerId));
    }
    
    @Test
    void testCancel_Success() {
        // Arrange
        order.setStatus(OrderStatus.AUTHORIZED);
        CancelRequest cancelRequest = new CancelRequest();
        cancelRequest.setTransactionId(transaction.getId());
        
        Transaction cancelTransaction = Transaction.builder()
                .id(UUID.randomUUID())
                .order(order)
                .transactionType(TransactionType.CANCEL)
                .status(TransactionStatus.PENDING)
                .amount(new BigDecimal("100.00"))
                .originalTransaction(transaction)
                .build();
        
        when(transactionService.getTransactionById(transaction.getId())).thenReturn(transaction);
        when(transactionService.createLinkedTransaction(any(), any(), any(), anyString(), any()))
                .thenReturn(cancelTransaction);
        
        AuthorizeNetClient.GatewayResponse gatewayResponse = 
                AuthorizeNetClient.GatewayResponse.builder()
                        .success(true)
                        .transactionId("gateway-cancel-123")
                        .message("Cancel successful")
                        .build();
        when(authorizeNetClient.createVoidTransaction(anyString())).thenReturn(gatewayResponse);
        
        // Act
        PaymentResponse response = paymentService.cancel(cancelRequest, customerId);
        
        // Assert
        assertNotNull(response);
        assertEquals(TransactionStatus.COMPLETED, response.getStatus());
        assertEquals(OrderStatus.CANCELLED, response.getOrderStatus());
        verify(transactionService).updateTransactionStatus(
                eq(transaction.getId()), 
                eq(TransactionStatus.CANCELLED),
                isNull(),
                isNull(),
                isNull()
        );
        verify(orderService).updateOrderStatus(order.getId(), OrderStatus.CANCELLED);
    }
    
    @Test
    void testRefund_FullRefund_Success() {
        // Arrange
        transaction.setTransactionType(TransactionType.PURCHASE);
        transaction.setStatus(TransactionStatus.COMPLETED);
        order.setStatus(OrderStatus.COMPLETED);
        
        RefundRequest refundRequest = new RefundRequest();
        refundRequest.setTransactionId(transaction.getId());
        refundRequest.setCurrency("USD");
        // amount is null for full refund
        
        Transaction refundTransaction = Transaction.builder()
                .id(UUID.randomUUID())
                .order(order)
                .transactionType(TransactionType.REFUND)
                .status(TransactionStatus.PENDING)
                .amount(new BigDecimal("100.00"))
                .originalTransaction(transaction)
                .build();
        
        when(transactionService.getTransactionById(transaction.getId())).thenReturn(transaction);
        when(transactionService.getTotalRefundedAmount(order.getId())).thenReturn(BigDecimal.ZERO);
        when(transactionService.createLinkedTransaction(any(), any(), any(), anyString(), any()))
                .thenReturn(refundTransaction);
        
        AuthorizeNetClient.GatewayResponse gatewayResponse = 
                AuthorizeNetClient.GatewayResponse.builder()
                        .success(true)
                        .transactionId("gateway-refund-123")
                        .message("Refund successful")
                        .build();
        when(authorizeNetClient.createRefundTransaction(anyString(), any(), anyString(), anyString(), anyString()))
                .thenReturn(gatewayResponse);
        
        // Act
        PaymentResponse response = paymentService.refund(refundRequest, customerId);
        
        // Assert
        assertNotNull(response);
        assertEquals(TransactionStatus.COMPLETED, response.getStatus());
        assertEquals(OrderStatus.REFUNDED, response.getOrderStatus());
    }
    
    @Test
    void testRefund_PartialRefund_Success() {
        // Arrange
        transaction.setTransactionType(TransactionType.PURCHASE);
        transaction.setStatus(TransactionStatus.COMPLETED);
        order.setStatus(OrderStatus.COMPLETED);
        
        RefundRequest refundRequest = new RefundRequest();
        refundRequest.setTransactionId(transaction.getId());
        refundRequest.setAmount(new BigDecimal("50.00"));
        refundRequest.setCurrency("USD");
        
        Transaction refundTransaction = Transaction.builder()
                .id(UUID.randomUUID())
                .order(order)
                .transactionType(TransactionType.REFUND)
                .status(TransactionStatus.PENDING)
                .amount(new BigDecimal("50.00"))
                .originalTransaction(transaction)
                .build();
        
        when(transactionService.getTransactionById(transaction.getId())).thenReturn(transaction);
        when(transactionService.getTotalRefundedAmount(order.getId())).thenReturn(BigDecimal.ZERO);
        when(transactionService.createLinkedTransaction(any(), any(), any(), anyString(), any()))
                .thenReturn(refundTransaction);
        
        AuthorizeNetClient.GatewayResponse gatewayResponse = 
                AuthorizeNetClient.GatewayResponse.builder()
                        .success(true)
                        .transactionId("gateway-refund-123")
                        .message("Refund successful")
                        .build();
        when(authorizeNetClient.createRefundTransaction(anyString(), any(), anyString(), anyString(), anyString()))
                .thenReturn(gatewayResponse);
        
        // Act
        PaymentResponse response = paymentService.refund(refundRequest, customerId);
        
        // Assert
        assertNotNull(response);
        assertEquals(TransactionStatus.COMPLETED, response.getStatus());
        assertEquals(OrderStatus.PARTIALLY_REFUNDED, response.getOrderStatus());
    }
    
    @Test
    void testRefund_ExceedsOriginalAmount() {
        // Arrange
        transaction.setTransactionType(TransactionType.PURCHASE);
        transaction.setStatus(TransactionStatus.COMPLETED);
        order.setStatus(OrderStatus.COMPLETED);
        
        RefundRequest refundRequest = new RefundRequest();
        refundRequest.setTransactionId(transaction.getId());
        refundRequest.setAmount(new BigDecimal("150.00")); // More than original
        refundRequest.setCurrency("USD");
        
        when(transactionService.getTransactionById(transaction.getId())).thenReturn(transaction);
        
        // Act & Assert
        assertThrows(ValidationException.class, 
                () -> paymentService.refund(refundRequest, customerId));
    }

    @Test
    void testRefund_CaptureUsesOriginalPaymentMethod() {
        // Arrange: capture transaction without paymentMethod, linked to original purchase with card data
        Transaction purchaseTx = Transaction.builder()
                .id(UUID.randomUUID())
                .order(order)
                .transactionType(TransactionType.PURCHASE)
                .status(TransactionStatus.COMPLETED)
                .amount(transaction.getAmount())
                .currency(transaction.getCurrency())
                .gatewayTransactionId(transaction.getGatewayTransactionId())
                .paymentMethod("{\"cardNumber\":\"4111111111111111\",\"expirationDate\":\"12/25\",\"cardholderName\":\"John Doe\"}")
                .build();
        Transaction captureTx = Transaction.builder()
                .id(UUID.randomUUID())
                .order(order)
                .transactionType(TransactionType.CAPTURE)
                .status(TransactionStatus.CAPTURED)
                .amount(transaction.getAmount())
                .currency(transaction.getCurrency())
                .gatewayTransactionId(transaction.getGatewayTransactionId())
                .paymentMethod(null)
                .originalTransaction(purchaseTx)
                .build();
        order.setStatus(OrderStatus.COMPLETED);

        RefundRequest refundRequest = new RefundRequest();
        refundRequest.setTransactionId(captureTx.getId());
        refundRequest.setAmount(new BigDecimal("50.00"));
        refundRequest.setCurrency(null); // should fall back to original currency

        Transaction refundTransaction = Transaction.builder()
                .id(UUID.randomUUID())
                .order(order)
                .transactionType(TransactionType.REFUND)
                .status(TransactionStatus.PENDING)
                .amount(new BigDecimal("50.00"))
                .originalTransaction(captureTx)
                .build();

        when(transactionService.getTransactionById(captureTx.getId())).thenReturn(captureTx);
        when(transactionService.getTotalRefundedAmount(order.getId())).thenReturn(BigDecimal.ZERO);
        when(transactionService.createLinkedTransaction(any(), any(), any(), anyString(), any()))
                .thenReturn(refundTransaction);

        AuthorizeNetClient.GatewayResponse gatewayResponse = AuthorizeNetClient.GatewayResponse.builder()
                .success(true)
                .transactionId("gateway-refund-123")
                .message("Refund successful")
                .build();
        when(authorizeNetClient.createRefundTransaction(anyString(), any(), anyString(), anyString(), anyString()))
                .thenReturn(gatewayResponse);

        // Act
        PaymentResponse response = paymentService.refund(refundRequest, customerId);

        // Assert
        assertNotNull(response);
        assertEquals(TransactionStatus.COMPLETED, response.getStatus());
        assertEquals(OrderStatus.PARTIALLY_REFUNDED, response.getOrderStatus());
        verify(authorizeNetClient).createRefundTransaction(
                eq(captureTx.getGatewayTransactionId()),
                eq(new BigDecimal("50.00")),
                eq("4111111111111111"),
                eq("12/25"),
                eq(captureTx.getCurrency()));
    }

    @Test
    void testRefund_MissingPaymentMethodThrowsValidation() {
        // Arrange: capture transaction with no paymentMethod and no chain to payment data
        transaction.setTransactionType(TransactionType.CAPTURE);
        transaction.setStatus(TransactionStatus.CAPTURED);
        transaction.setPaymentMethod(null);
        transaction.setOriginalTransaction(null);
        order.setStatus(OrderStatus.COMPLETED);

        RefundRequest refundRequest = new RefundRequest();
        refundRequest.setTransactionId(transaction.getId());
        refundRequest.setAmount(new BigDecimal("10.00"));

        when(transactionService.getTransactionById(transaction.getId())).thenReturn(transaction);
        when(transactionService.getTotalRefundedAmount(order.getId())).thenReturn(BigDecimal.ZERO);

        // Act & Assert
        assertThrows(ValidationException.class, () -> paymentService.refund(refundRequest, customerId));
    }
}
