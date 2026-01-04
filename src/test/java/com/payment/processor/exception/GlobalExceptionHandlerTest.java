package com.payment.processor.exception;

import com.payment.processor.dto.ErrorResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {
    
    private GlobalExceptionHandler exceptionHandler;
    private WebRequest webRequest;
    
    @BeforeEach
    void setUp() {
        exceptionHandler = new GlobalExceptionHandler();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/payments/purchase");
        webRequest = new ServletWebRequest(request);
    }
    
    @Test
    void testHandleTransactionNotFound() {
        // Arrange
        UUID transactionId = UUID.randomUUID();
        TransactionNotFoundException ex = new TransactionNotFoundException(transactionId);
        
        // Act
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleTransactionNotFound(ex, webRequest);
        
        // Assert
        assertNotNull(response);
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Transaction Not Found", response.getBody().getError());
        assertEquals(transactionId.toString(), response.getBody().getTransactionId());
    }
    
    @Test
    void testHandleInvalidTransactionState() {
        // Arrange
        InvalidTransactionStateException ex = new InvalidTransactionStateException("Invalid state");
        
        // Act
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleInvalidTransactionState(ex, webRequest);
        
        // Assert
        assertNotNull(response);
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Invalid Transaction State", response.getBody().getError());
        assertEquals("INVALID_STATE", response.getBody().getErrorCode());
    }
    
    @Test
    void testHandlePaymentGatewayException() {
        // Arrange
        PaymentGatewayException ex = new PaymentGatewayException("Gateway error", "ERROR_CODE");
        
        // Act
        ResponseEntity<ErrorResponse> response = exceptionHandler.handlePaymentGatewayException(ex, webRequest);
        
        // Assert
        assertNotNull(response);
        assertEquals(HttpStatus.BAD_GATEWAY, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Payment Gateway Error", response.getBody().getError());
        assertEquals("ERROR_CODE", response.getBody().getErrorCode());
    }
    
    @Test
    void testHandleValidationException() {
        // Arrange
        ValidationException ex = new ValidationException("Validation failed");
        
        // Act
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleValidationException(ex, webRequest);
        
        // Assert
        assertNotNull(response);
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Validation Error", response.getBody().getError());
        assertEquals("VALIDATION_ERROR", response.getBody().getErrorCode());
    }
    
    @Test
    void testHandleGenericException() {
        // Arrange
        Exception ex = new Exception("Generic error");
        
        // Act
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleGenericException(ex, webRequest);
        
        // Assert
        assertNotNull(response);
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Internal Server Error", response.getBody().getError());
    }

    @Test
    void testHandleMethodArgumentNotValid() {
        // Arrange
        org.springframework.validation.BindingResult bindingResult =
            new org.springframework.validation.BeanPropertyBindingResult(new Object(), "test");
        bindingResult.addError(new org.springframework.validation.FieldError(
            "paymentRequest", "amount", "must be greater than 0"));

        org.springframework.web.bind.MethodArgumentNotValidException ex =
            new org.springframework.web.bind.MethodArgumentNotValidException(
                null, bindingResult);

        // Act
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleMethodArgumentNotValid(ex, webRequest);

        // Assert
        assertNotNull(response);
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Validation Error", response.getBody().getError());
        assertTrue(response.getBody().getMessage().contains("amount"));
    }

    @Test
    void testErrorResponseStructure() {
        // Test that error response contains all required fields
        ValidationException ex = new ValidationException("Test validation");

        ResponseEntity<ErrorResponse> response = exceptionHandler.handleValidationException(ex, webRequest);

        ErrorResponse errorResponse = response.getBody();
        assertNotNull(errorResponse);
        assertNotNull(errorResponse.getTimestamp());
        assertEquals(400, errorResponse.getStatus());
        assertNotNull(errorResponse.getError());
        assertNotNull(errorResponse.getMessage());
        assertNotNull(errorResponse.getPath());
        assertNotNull(errorResponse.getErrorCode());
    }
}
