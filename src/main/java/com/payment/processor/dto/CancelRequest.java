package com.payment.processor.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CancelRequest {
    
    @NotNull(message = "Transaction ID is required")
    private UUID transactionId;
}

