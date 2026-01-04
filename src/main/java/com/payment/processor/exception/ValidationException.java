package com.payment.processor.exception;

public class ValidationException extends PaymentException {
    
    public ValidationException(String message) {
        super(message);
    }
}

