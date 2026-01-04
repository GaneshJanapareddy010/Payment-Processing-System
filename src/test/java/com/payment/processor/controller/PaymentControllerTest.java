package com.payment.processor.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.payment.processor.dto.CancelRequest;
import com.payment.processor.dto.CaptureRequest;
import com.payment.processor.dto.PaymentRequest;
import com.payment.processor.dto.PaymentResponse;
import com.payment.processor.dto.RefundRequest;
import com.payment.processor.entity.OrderStatus;
import com.payment.processor.entity.TransactionStatus;
import com.payment.processor.security.JwtTokenProvider;
import com.payment.processor.service.PaymentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PaymentController.class)
@AutoConfigureMockMvc(addFilters = false)
class PaymentControllerTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @MockBean
    private PaymentService paymentService;

    @MockBean
    private JwtTokenProvider jwtTokenProvider;

    @MockBean
    private com.payment.processor.security.JwtAuthenticationFilter jwtAuthenticationFilter;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @WithMockUser(username = "testuser")
    void testPurchase_Success() throws Exception {
        PaymentRequest request = new PaymentRequest();
        request.setAmount(new BigDecimal("100.00"));
        request.setCurrency("USD");
        request.setCardNumber("4111111111111111");
        request.setExpirationDate("2025-12");
        request.setCvv("123");
        
        PaymentResponse response = PaymentResponse.builder()
                .transactionId(UUID.randomUUID())
                .orderId(UUID.randomUUID())
                .orderNumber("ORD-123")
                .gatewayTransactionId("gateway-123")
                .status(TransactionStatus.COMPLETED)
                .orderStatus(OrderStatus.COMPLETED)
                .amount(new BigDecimal("100.00"))
                .currency("USD")
                .message("Transaction approved")
                .build();
        
        when(paymentService.purchase(any(PaymentRequest.class), anyString()))
                .thenReturn(response);
        
        mockMvc.perform(post("/api/payments/purchase")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.orderStatus").value("COMPLETED"));
    }
    
    @Test
    @WithMockUser(username = "testuser")
    void testAuthorize_Success() throws Exception {
        PaymentRequest request = new PaymentRequest();
        request.setAmount(new BigDecimal("100.00"));
        request.setCurrency("USD");
        request.setCardNumber("4111111111111111");
        request.setExpirationDate("2025-12");
        request.setCvv("123");
        
        PaymentResponse response = PaymentResponse.builder()
                .transactionId(UUID.randomUUID())
                .orderId(UUID.randomUUID())
                .orderNumber("ORD-123")
                .gatewayTransactionId("gateway-123")
                .status(TransactionStatus.AUTHORIZED)
                .orderStatus(OrderStatus.AUTHORIZED)
                .amount(new BigDecimal("100.00"))
                .currency("USD")
                .message("Transaction authorized")
                .build();
        
        when(paymentService.authorize(any(PaymentRequest.class), anyString()))
                .thenReturn(response);
        
        mockMvc.perform(post("/api/payments/authorize")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("AUTHORIZED"))
                .andExpect(jsonPath("$.orderStatus").value("AUTHORIZED"));
    }
    
    @Test
    @WithMockUser(username = "testuser")
    void testCapture_Success() throws Exception {
        CaptureRequest request = new CaptureRequest();
        request.setTransactionId(UUID.randomUUID());
        
        PaymentResponse response = PaymentResponse.builder()
                .transactionId(UUID.randomUUID())
                .orderId(UUID.randomUUID())
                .orderNumber("ORD-123")
                .gatewayTransactionId("gateway-capture-123")
                .status(TransactionStatus.COMPLETED)
                .orderStatus(OrderStatus.COMPLETED)
                .amount(new BigDecimal("100.00"))
                .currency("USD")
                .message("Capture successful")
                .build();
        
        when(paymentService.capture(any(CaptureRequest.class), anyString()))
                .thenReturn(response);
        
        mockMvc.perform(post("/api/payments/capture")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    @WithMockUser(username = "testuser")
    void testCancel_Success() throws Exception {
        CancelRequest request = new CancelRequest();
        request.setTransactionId(UUID.randomUUID());

        PaymentResponse response = PaymentResponse.builder()
                .transactionId(UUID.randomUUID())
                .orderId(UUID.randomUUID())
                .orderNumber("ORD-123")
                .gatewayTransactionId("gateway-cancel-123")
                .status(TransactionStatus.COMPLETED)
                .orderStatus(OrderStatus.CANCELLED)
                .amount(new BigDecimal("100.00"))
                .currency("USD")
                .message("Cancel successful")
                .build();

        when(paymentService.cancel(any(CancelRequest.class), anyString()))
                .thenReturn(response);

        mockMvc.perform(post("/api/payments/cancel")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.orderStatus").value("CANCELLED"));
    }

    @Test
    @WithMockUser(username = "testuser")
    void testRefund_Success() throws Exception {
        RefundRequest request = new RefundRequest();
        request.setTransactionId(UUID.randomUUID());
        request.setAmount(new BigDecimal("50.00"));
        request.setCurrency("USD");

        PaymentResponse response = PaymentResponse.builder()
                .transactionId(UUID.randomUUID())
                .orderId(UUID.randomUUID())
                .orderNumber("ORD-123")
                .gatewayTransactionId("gateway-refund-123")
                .status(TransactionStatus.COMPLETED)
                .orderStatus(OrderStatus.PARTIALLY_REFUNDED)
                .amount(new BigDecimal("50.00"))
                .currency("USD")
                .message("Refund successful")
                .build();

        when(paymentService.refund(any(RefundRequest.class), anyString()))
                .thenReturn(response);

        mockMvc.perform(post("/api/payments/refund")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.orderStatus").value("PARTIALLY_REFUNDED"));
    }
}
