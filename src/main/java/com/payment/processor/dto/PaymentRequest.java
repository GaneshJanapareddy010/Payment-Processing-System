package com.payment.processor.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PaymentRequest {
    
    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
    private BigDecimal amount;
    
    private String currency = "USD";
    
    @NotBlank(message = "Card number is required")
    private String cardNumber;
    
    @NotBlank(message = "Expiration date is required")
    @Pattern(regexp = "^\\d{4}-\\d{2}$", message = "Expiration date must be in YYYY-MM format (e.g., 2025-12)")
    private String expirationDate; // Format: YYYY-MM (gYearMonth format as per Authorize.Net specification)
    
    @NotBlank(message = "CVV is required")
    private String cvv;
    
    private String cardholderName;
    
    private String billingAddress;
    
    private String billingCity;
    
    private String billingState;
    
    private String billingZip;
    
    private String billingCountry = "US";
}

