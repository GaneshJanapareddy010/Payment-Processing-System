package com.payment.processor.exception;

public class InvalidTransactionStateException extends PaymentException {
    
    public InvalidTransactionStateException(String message) {
        super(message);
    }
}

