package com.payment.processor.integration;

import com.payment.processor.config.AuthorizeNetConfig;
import com.payment.processor.dto.PaymentRequest;
import com.payment.processor.exception.PaymentGatewayException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.authorize.api.contract.v1.*;
import net.authorize.api.controller.CreateTransactionController;
import net.authorize.api.controller.base.ApiOperationBase;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
@RequiredArgsConstructor
@Slf4j
public class AuthorizeNetClient {
    
    private final AuthorizeNetConfig config;
    
    public GatewayResponse createPurchaseTransaction(PaymentRequest request) {
        log.debug("Creating purchase transaction for amount: {}", request.getAmount());
        
        ApiOperationBase.setEnvironment(config.isSandbox() 
                ? net.authorize.Environment.SANDBOX 
                : net.authorize.Environment.PRODUCTION);
        
        MerchantAuthenticationType merchantAuthentication = new MerchantAuthenticationType();
        merchantAuthentication.setName(config.getApiLoginId());
        merchantAuthentication.setTransactionKey(config.getTransactionKey());
        
        CreditCardType creditCard = new CreditCardType();
        creditCard.setCardNumber(request.getCardNumber().replaceAll("\\s+", ""));
        creditCard.setExpirationDate(convertExpirationDate(request.getExpirationDate()));
        creditCard.setCardCode(request.getCvv());
        
        PaymentType paymentType = new PaymentType();
        paymentType.setCreditCard(creditCard);
        
        TransactionRequestType transactionRequest = new TransactionRequestType();
        transactionRequest.setTransactionType(TransactionTypeEnum.AUTH_CAPTURE_TRANSACTION.value());
        transactionRequest.setAmount(request.getAmount());
        transactionRequest.setPayment(paymentType);
        
        // Add billing address if provided
        if (request.getBillingAddress() != null) {
            CustomerAddressType billingAddress = new CustomerAddressType();
            billingAddress.setFirstName(request.getCardholderName() != null 
                    ? request.getCardholderName().split(" ")[0] : "");
            billingAddress.setLastName(request.getCardholderName() != null 
                    && request.getCardholderName().split(" ").length > 1
                    ? request.getCardholderName().split(" ")[1] : "");
            billingAddress.setAddress(request.getBillingAddress());
            billingAddress.setCity(request.getBillingCity());
            billingAddress.setState(request.getBillingState());
            billingAddress.setZip(request.getBillingZip());
            billingAddress.setCountry(request.getBillingCountry());
            transactionRequest.setBillTo(billingAddress);
        }
        
        CreateTransactionRequest apiRequest = new CreateTransactionRequest();
        apiRequest.setMerchantAuthentication(merchantAuthentication);
        apiRequest.setTransactionRequest(transactionRequest);
        
        CreateTransactionController controller = new CreateTransactionController(apiRequest);
        controller.execute();
        
        CreateTransactionResponse response = controller.getApiResponse();
        
        return processResponse(response);
    }
    
    public GatewayResponse createAuthorizeTransaction(PaymentRequest request) {
        log.debug("Creating authorize transaction for amount: {}", request.getAmount());
        
        ApiOperationBase.setEnvironment(config.isSandbox() 
                ? net.authorize.Environment.SANDBOX 
                : net.authorize.Environment.PRODUCTION);
        
        MerchantAuthenticationType merchantAuthentication = new MerchantAuthenticationType();
        merchantAuthentication.setName(config.getApiLoginId());
        merchantAuthentication.setTransactionKey(config.getTransactionKey());
        
        CreditCardType creditCard = new CreditCardType();
        creditCard.setCardNumber(request.getCardNumber().replaceAll("\\s+", ""));
        creditCard.setExpirationDate(convertExpirationDate(request.getExpirationDate()));
        creditCard.setCardCode(request.getCvv());
        
        PaymentType paymentType = new PaymentType();
        paymentType.setCreditCard(creditCard);
        
        TransactionRequestType transactionRequest = new TransactionRequestType();
        transactionRequest.setTransactionType(TransactionTypeEnum.AUTH_ONLY_TRANSACTION.value());
        transactionRequest.setAmount(request.getAmount());
        transactionRequest.setPayment(paymentType);
        
        if (request.getBillingAddress() != null) {
            CustomerAddressType billingAddress = new CustomerAddressType();
            billingAddress.setFirstName(request.getCardholderName() != null 
                    ? request.getCardholderName().split(" ")[0] : "");
            billingAddress.setLastName(request.getCardholderName() != null 
                    && request.getCardholderName().split(" ").length > 1
                    ? request.getCardholderName().split(" ")[1] : "");
            billingAddress.setAddress(request.getBillingAddress());
            billingAddress.setCity(request.getBillingCity());
            billingAddress.setState(request.getBillingState());
            billingAddress.setZip(request.getBillingZip());
            billingAddress.setCountry(request.getBillingCountry());
            transactionRequest.setBillTo(billingAddress);
        }
        
        CreateTransactionRequest apiRequest = new CreateTransactionRequest();
        apiRequest.setMerchantAuthentication(merchantAuthentication);
        apiRequest.setTransactionRequest(transactionRequest);
        
        CreateTransactionController controller = new CreateTransactionController(apiRequest);
        controller.execute();
        
        CreateTransactionResponse response = controller.getApiResponse();
        
        return processResponse(response);
    }
    
    public GatewayResponse createCaptureTransaction(String originalTransactionId, BigDecimal amount) {
        log.debug("Creating capture transaction for original transaction: {}", originalTransactionId);
        
        ApiOperationBase.setEnvironment(config.isSandbox() 
                ? net.authorize.Environment.SANDBOX 
                : net.authorize.Environment.PRODUCTION);
        
        MerchantAuthenticationType merchantAuthentication = new MerchantAuthenticationType();
        merchantAuthentication.setName(config.getApiLoginId());
        merchantAuthentication.setTransactionKey(config.getTransactionKey());
        
        TransactionRequestType transactionRequest = new TransactionRequestType();
        transactionRequest.setTransactionType(TransactionTypeEnum.PRIOR_AUTH_CAPTURE_TRANSACTION.value());
        transactionRequest.setRefTransId(originalTransactionId);
        if (amount != null) {
            transactionRequest.setAmount(amount);
        }
        
        CreateTransactionRequest apiRequest = new CreateTransactionRequest();
        apiRequest.setMerchantAuthentication(merchantAuthentication);
        apiRequest.setTransactionRequest(transactionRequest);
        
        CreateTransactionController controller = new CreateTransactionController(apiRequest);
        controller.execute();
        
        CreateTransactionResponse response = controller.getApiResponse();
        
        return processResponse(response);
    }
    
    public GatewayResponse createVoidTransaction(String originalTransactionId) {
        log.debug("Creating void transaction for original transaction: {}", originalTransactionId);
        
        ApiOperationBase.setEnvironment(config.isSandbox() 
                ? net.authorize.Environment.SANDBOX 
                : net.authorize.Environment.PRODUCTION);
        
        MerchantAuthenticationType merchantAuthentication = new MerchantAuthenticationType();
        merchantAuthentication.setName(config.getApiLoginId());
        merchantAuthentication.setTransactionKey(config.getTransactionKey());
        
        TransactionRequestType transactionRequest = new TransactionRequestType();
        transactionRequest.setTransactionType(TransactionTypeEnum.VOID_TRANSACTION.value());
        transactionRequest.setRefTransId(originalTransactionId);
        
        CreateTransactionRequest apiRequest = new CreateTransactionRequest();
        apiRequest.setMerchantAuthentication(merchantAuthentication);
        apiRequest.setTransactionRequest(transactionRequest);
        
        CreateTransactionController controller = new CreateTransactionController(apiRequest);
        controller.execute();
        
        CreateTransactionResponse response = controller.getApiResponse();
        
        return processResponse(response);
    }
    
    public GatewayResponse createRefundTransaction(String originalTransactionId, BigDecimal amount, 
                                                   String cardNumber, String expirationDate, String currency) {
        log.debug("Creating refund transaction for original transaction: {}", originalTransactionId);
        
        ApiOperationBase.setEnvironment(config.isSandbox() 
                ? net.authorize.Environment.SANDBOX 
                : net.authorize.Environment.PRODUCTION);
        
        MerchantAuthenticationType merchantAuthentication = new MerchantAuthenticationType();
        merchantAuthentication.setName(config.getApiLoginId());
        merchantAuthentication.setTransactionKey(config.getTransactionKey());
        
        CreditCardType creditCard = new CreditCardType();
        creditCard.setCardNumber(cardNumber.replaceAll("\\s+", ""));
        creditCard.setExpirationDate(convertExpirationDate(expirationDate));
        
        PaymentType paymentType = new PaymentType();
        paymentType.setCreditCard(creditCard);
        
        TransactionRequestType transactionRequest = new TransactionRequestType();
        transactionRequest.setTransactionType(TransactionTypeEnum.REFUND_TRANSACTION.value());
        transactionRequest.setRefTransId(originalTransactionId);
        transactionRequest.setAmount(amount);
        transactionRequest.setPayment(paymentType);
        if (currency != null) {
            transactionRequest.setCurrencyCode(currency);
        }

        CreateTransactionRequest apiRequest = new CreateTransactionRequest();
        apiRequest.setMerchantAuthentication(merchantAuthentication);
        apiRequest.setTransactionRequest(transactionRequest);
        
        CreateTransactionController controller = new CreateTransactionController(apiRequest);
        controller.execute();
        
        CreateTransactionResponse response = controller.getApiResponse();
        
        return processResponse(response);
    }
    
    /**
     * Converts expiration date from YYYY-MM format (API spec) to MM/YYYY format (Authorize.Net SDK requirement)
     */
    private String convertExpirationDate(String expirationDate) {
        if (expirationDate == null || expirationDate.isEmpty()) {
            return expirationDate;
        }
        
        // If already in MM/YYYY or MM/YY format, return as-is
        if (expirationDate.matches("\\d{2}/\\d{2,4}")) {
            return expirationDate;
        }
        
        // Convert from YYYY-MM to MM/YYYY
        if (expirationDate.matches("\\d{4}-\\d{2}")) {
            String[] parts = expirationDate.split("-");
            return parts[1] + "/" + parts[0]; // MM/YYYY
        }
        
        // If format is not recognized, return as-is (let SDK handle validation)
        return expirationDate;
    }
    
    private GatewayResponse processResponse(CreateTransactionResponse response) {
        if (response == null) {
            throw new PaymentGatewayException("No response from payment gateway", "NO_RESPONSE");
        }
        
        if (response.getMessages().getResultCode() == MessageTypeEnum.OK) {
            TransactionResponse transactionResponse = response.getTransactionResponse();
            if (transactionResponse != null && transactionResponse.getResponseCode().equals("1")) {
                return GatewayResponse.builder()
                        .success(true)
                        .transactionId(transactionResponse.getTransId())
                        .message(transactionResponse.getMessages().getMessage().get(0).getDescription())
                        .build();
            } else {
                String errorCode = transactionResponse != null 
                        ? transactionResponse.getResponseCode() 
                        : "UNKNOWN";
                String errorMessage = transactionResponse != null 
                        && transactionResponse.getErrors() != null
                        && !transactionResponse.getErrors().getError().isEmpty()
                        ? transactionResponse.getErrors().getError().get(0).getErrorText()
                        : "Transaction failed";
                throw new PaymentGatewayException(errorMessage, errorCode);
            }
        } else {
            String errorCode = response.getMessages().getMessage().get(0).getCode();
            String errorMessage = response.getMessages().getMessage().get(0).getText();
            throw new PaymentGatewayException(errorMessage, errorCode);
        }
    }
    
    @lombok.Builder
    @lombok.Data
    public static class GatewayResponse {
        private boolean success;
        private String transactionId;
        private String message;
    }
}

