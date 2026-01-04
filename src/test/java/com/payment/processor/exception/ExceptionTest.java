package com.payment.processor.exception;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ExceptionTest {

    @Test
    void testPaymentException() {
        // Act
        PaymentException ex = new PaymentException("Payment failed");

        // Assert
        assertEquals("Payment failed", ex.getMessage());
        assertNull(ex.getCause());
    }

    @Test
    void testPaymentExceptionWithCause() {
        // Arrange
        RuntimeException cause = new RuntimeException("Root cause");

        // Act
        PaymentException ex = new PaymentException("Payment failed", cause);

        // Assert
        assertEquals("Payment failed", ex.getMessage());
        assertEquals(cause, ex.getCause());
    }

    @Test
    void testValidationException() {
        // Act
        ValidationException ex = new ValidationException("Invalid input");

        // Assert
        assertEquals("Invalid input", ex.getMessage());
    }

    @Test
    void testTransactionNotFoundException() {
        // Arrange
        UUID transactionId = UUID.randomUUID();

        // Act
        TransactionNotFoundException ex = new TransactionNotFoundException(transactionId);

        // Assert
        assertTrue(ex.getMessage().contains(transactionId.toString()));
        assertEquals(transactionId, ex.getTransactionId());
    }

    @Test
    void testPaymentGatewayException() {
        // Act
        PaymentGatewayException ex = new PaymentGatewayException("Gateway error", "E00001");

        // Assert
        assertEquals("Gateway error", ex.getMessage());
        assertEquals("E00001", ex.getErrorCode());
    }

    @Test
    void testPaymentGatewayExceptionWithCause() {
        // Arrange
        RuntimeException cause = new RuntimeException("Network error");

        // Act
        PaymentGatewayException ex = new PaymentGatewayException("Gateway error", "E00001", cause);

        // Assert
        assertEquals("Gateway error", ex.getMessage());
        assertEquals("E00001", ex.getErrorCode());
        assertEquals(cause, ex.getCause());
    }

    @Test
    void testInvalidTransactionStateException() {
        // Act
        InvalidTransactionStateException ex = new InvalidTransactionStateException("Cannot capture completed transaction");

        // Assert
        assertEquals("Cannot capture completed transaction", ex.getMessage());
    }

    @Test
    void testInvalidTransactionStateExceptionWithDetails() {
        // Arrange
        String currentState = "COMPLETED";
        String expectedState = "AUTHORIZED";
        String message = String.format("Transaction must be in %s state to capture. Current status: %s",
                expectedState, currentState);

        // Act
        InvalidTransactionStateException ex = new InvalidTransactionStateException(message);

        // Assert
        assertTrue(ex.getMessage().contains(currentState));
        assertTrue(ex.getMessage().contains(expectedState));
    }
}

