package com.payment.processor.controller;

import com.payment.processor.dto.*;
import com.payment.processor.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {
    
    private final PaymentService paymentService;
    
    @PostMapping("/purchase")
    public ResponseEntity<PaymentResponse> purchase(
            @Valid @RequestBody PaymentRequest request,
            @AuthenticationPrincipal(expression = "username") String customerId) {
        PaymentResponse response = paymentService.purchase(request, customerId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
    
    @PostMapping("/authorize")
    public ResponseEntity<PaymentResponse> authorize(
            @Valid @RequestBody PaymentRequest request,
            @AuthenticationPrincipal(expression = "username") String customerId) {
        PaymentResponse response = paymentService.authorize(request, customerId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
    
    @PostMapping("/capture")
    public ResponseEntity<PaymentResponse> capture(
            @Valid @RequestBody CaptureRequest request,
            @AuthenticationPrincipal(expression = "username") String customerId) {
        PaymentResponse response = paymentService.capture(request, customerId);
        return ResponseEntity.ok(response);
    }
    
    @PostMapping("/cancel")
    public ResponseEntity<PaymentResponse> cancel(
            @Valid @RequestBody CancelRequest request,
            @AuthenticationPrincipal(expression = "username") String customerId) {
        PaymentResponse response = paymentService.cancel(request, customerId);
        return ResponseEntity.ok(response);
    }
    
    @PostMapping("/refund")
    public ResponseEntity<PaymentResponse> refund(
            @Valid @RequestBody RefundRequest request,
            @AuthenticationPrincipal(expression = "username") String customerId) {
        PaymentResponse response = paymentService.refund(request, customerId);
        return ResponseEntity.ok(response);
    }
}
