package com.payment.processor.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CaptureRequest {
    
    @NotNull(message = "Transaction ID is required")
    private UUID transactionId;
    
    private String currency = "USD";
}

