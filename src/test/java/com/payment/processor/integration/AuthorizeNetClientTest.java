package com.payment.processor.integration;

import com.payment.processor.config.AuthorizeNetConfig;
import com.payment.processor.dto.PaymentRequest;
import net.authorize.api.contract.v1.CreateTransactionResponse;
import net.authorize.api.contract.v1.MessageTypeEnum;
import net.authorize.api.contract.v1.MessagesType;
import net.authorize.api.contract.v1.TransactionResponse;
import net.authorize.api.controller.CreateTransactionController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.mockConstruction;

@ExtendWith(MockitoExtension.class)
class AuthorizeNetClientTest {
    
    @Mock
    private AuthorizeNetConfig config;
    
    @InjectMocks
    private AuthorizeNetClient authorizeNetClient;

    private PaymentRequest paymentRequest;

    @BeforeEach
    void setUp() {
        when(config.getApiLoginId()).thenReturn("test_login_id");
        when(config.getTransactionKey()).thenReturn("test_transaction_key");
        when(config.isSandbox()).thenReturn(true);

        paymentRequest = new PaymentRequest();
        paymentRequest.setAmount(new BigDecimal("100.00"));
        paymentRequest.setCurrency("USD");
        paymentRequest.setCardNumber("4111111111111111");
        paymentRequest.setExpirationDate("2026-12");
        paymentRequest.setCvv("123");
        paymentRequest.setCardholderName("John Doe");
    }

    @Test
    void createPurchaseTransaction_returnsSuccessfulResponse() {
        CreateTransactionResponse apiResponse = buildSuccessResponse("purchase-123", "Approved");
        PaymentRequest request = paymentRequest;

        try (MockedConstruction<CreateTransactionController> mocked = mockConstruction(
                CreateTransactionController.class,
                (mock, ctx) -> when(mock.getApiResponse()).thenReturn(apiResponse))) {
            AuthorizeNetClient.GatewayResponse response = authorizeNetClient.createPurchaseTransaction(request);
            assertTrue(response.isSuccess());
            assertEquals("purchase-123", response.getTransactionId());
            assertEquals("Approved", response.getMessage());
            assertEquals(1, mocked.constructed().size());
        }
    }

    @Test
    void createAuthorizeTransaction_returnsSuccessfulResponse() {
        CreateTransactionResponse apiResponse = buildSuccessResponse("auth-123", "Authorized");

        try (MockedConstruction<CreateTransactionController> mocked = mockConstruction(
                CreateTransactionController.class,
                (mock, ctx) -> when(mock.getApiResponse()).thenReturn(apiResponse))) {
            AuthorizeNetClient.GatewayResponse response = authorizeNetClient.createAuthorizeTransaction(paymentRequest);
            assertTrue(response.isSuccess());
            assertEquals("auth-123", response.getTransactionId());
            assertEquals("Authorized", response.getMessage());
            assertEquals(1, mocked.constructed().size());
        }
    }

    @Test
    void createCaptureTransaction_returnsSuccessfulResponse() {
        CreateTransactionResponse apiResponse = buildSuccessResponse("capture-123", "Captured");

        try (MockedConstruction<CreateTransactionController> mocked = mockConstruction(
                CreateTransactionController.class,
                (mock, ctx) -> when(mock.getApiResponse()).thenReturn(apiResponse))) {
            AuthorizeNetClient.GatewayResponse response = authorizeNetClient.createCaptureTransaction("orig-1", new BigDecimal("50.00"));
            assertTrue(response.isSuccess());
            assertEquals("capture-123", response.getTransactionId());
            assertEquals("Captured", response.getMessage());
            assertEquals(1, mocked.constructed().size());
        }
    }

    @Test
    void createVoidTransaction_returnsSuccessfulResponse() {
        CreateTransactionResponse apiResponse = buildSuccessResponse("void-123", "Voided");

        try (MockedConstruction<CreateTransactionController> mocked = mockConstruction(
                CreateTransactionController.class,
                (mock, ctx) -> when(mock.getApiResponse()).thenReturn(apiResponse))) {
            AuthorizeNetClient.GatewayResponse response = authorizeNetClient.createVoidTransaction("orig-1");
            assertTrue(response.isSuccess());
            assertEquals("void-123", response.getTransactionId());
            assertEquals("Voided", response.getMessage());
            assertEquals(1, mocked.constructed().size());
        }
    }

    @Test
    void createRefundTransaction_returnsSuccessfulResponse() {
        CreateTransactionResponse apiResponse = buildSuccessResponse("refund-123", "Refunded");

        try (MockedConstruction<CreateTransactionController> mocked = mockConstruction(
                CreateTransactionController.class,
                (mock, ctx) -> when(mock.getApiResponse()).thenReturn(apiResponse))) {
            AuthorizeNetClient.GatewayResponse response = authorizeNetClient.createRefundTransaction(
                    "orig-1", new BigDecimal("25.00"), "4111111111111111", "2026-12", "USD");
            assertTrue(response.isSuccess());
            assertEquals("refund-123", response.getTransactionId());
            assertEquals("Refunded", response.getMessage());
            assertEquals(1, mocked.constructed().size());
        }
    }

    private CreateTransactionResponse buildSuccessResponse(String transactionId, String description) {
        CreateTransactionResponse response = new CreateTransactionResponse();

        TransactionResponse transactionResponse = new TransactionResponse();
        transactionResponse.setTransId(transactionId);
        transactionResponse.setResponseCode("1");
        TransactionResponse.Messages txnMessages = new TransactionResponse.Messages();
        TransactionResponse.Messages.Message txnMsg = new TransactionResponse.Messages.Message();
        txnMsg.setDescription(description);
        txnMessages.getMessage().add(txnMsg);
        transactionResponse.setMessages(txnMessages);
        response.setTransactionResponse(transactionResponse);

        MessagesType messagesType = new MessagesType();
        messagesType.setResultCode(MessageTypeEnum.OK);
        MessagesType.Message message = new MessagesType.Message();
        message.setCode("I00001");
        message.setText("Successful.");
        messagesType.getMessage().add(message);
        response.setMessages(messagesType);

        return response;
    }
}
