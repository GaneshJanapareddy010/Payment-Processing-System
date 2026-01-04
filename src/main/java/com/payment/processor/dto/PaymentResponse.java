package com.payment.processor.dto;

import com.payment.processor.entity.OrderStatus;
import com.payment.processor.entity.TransactionStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentResponse {
    
    private UUID transactionId;
    private UUID orderId;
    private String orderNumber;
    private String gatewayTransactionId;
    private TransactionStatus status;
    private OrderStatus orderStatus;
    private BigDecimal amount;
    private String currency;
    private String message;
    private LocalDateTime timestamp;
}

