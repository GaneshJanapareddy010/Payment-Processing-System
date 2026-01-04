package com.payment.processor.entity;

public enum OrderStatus {
    PENDING,
    AUTHORIZED,
    COMPLETED,
    FAILED,
    CANCELLED,
    PARTIALLY_REFUNDED,
    REFUNDED
}

