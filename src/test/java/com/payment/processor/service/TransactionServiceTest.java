package com.payment.processor.service;

import com.payment.processor.entity.Order;
import com.payment.processor.entity.Transaction;
import com.payment.processor.entity.TransactionStatus;
import com.payment.processor.entity.TransactionType;
import com.payment.processor.exception.TransactionNotFoundException;
import com.payment.processor.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {
    
    @Mock
    private TransactionRepository transactionRepository;
    
    @InjectMocks
    private TransactionService transactionService;
    
    private Order order;
    private Transaction transaction;
    
    @BeforeEach
    void setUp() {
        order = Order.builder()
                .id(UUID.randomUUID())
                .orderNumber("ORD-123")
                .customerId("customer123")
                .totalAmount(new BigDecimal("100.00"))
                .build();
        
        transaction = Transaction.builder()
                .id(UUID.randomUUID())
                .order(order)
                .transactionType(TransactionType.AUTHORIZE)
                .status(TransactionStatus.PENDING)
                .amount(new BigDecimal("100.00"))
                .currency("USD")
                .build();
    }
    
    @Test
    void testCreateTransaction_Success() {
        // Arrange
        when(transactionRepository.save(any(Transaction.class))).thenReturn(transaction);
        
        // Act
        Transaction result = transactionService.createTransaction(
                order, TransactionType.AUTHORIZE, new BigDecimal("100.00"), "USD", null);
        
        // Assert
        assertNotNull(result);
        assertEquals(TransactionType.AUTHORIZE, result.getTransactionType());
        assertEquals(TransactionStatus.PENDING, result.getStatus());
        verify(transactionRepository).save(any(Transaction.class));
    }
    
    @Test
    void testUpdateTransactionStatus_Success() {
        // Arrange
        when(transactionRepository.findById(transaction.getId())).thenReturn(Optional.of(transaction));
        when(transactionRepository.save(any(Transaction.class))).thenReturn(transaction);
        
        // Act
        Transaction result = transactionService.updateTransactionStatus(
                transaction.getId(), TransactionStatus.COMPLETED, "gateway-123", null, null);
        
        // Assert
        assertNotNull(result);
        assertEquals(TransactionStatus.COMPLETED, result.getStatus());
        assertEquals("gateway-123", result.getGatewayTransactionId());
        verify(transactionRepository).findById(transaction.getId());
        verify(transactionRepository).save(transaction);
    }
    
    @Test
    void testGetTransactionById_Success() {
        // Arrange
        when(transactionRepository.findById(transaction.getId())).thenReturn(Optional.of(transaction));
        
        // Act
        Transaction result = transactionService.getTransactionById(transaction.getId());
        
        // Assert
        assertNotNull(result);
        assertEquals(transaction.getId(), result.getId());
        verify(transactionRepository).findById(transaction.getId());
    }
    
    @Test
    void testGetTransactionById_NotFound() {
        // Arrange
        UUID transactionId = UUID.randomUUID();
        when(transactionRepository.findById(transactionId)).thenReturn(Optional.empty());
        
        // Act & Assert
        assertThrows(TransactionNotFoundException.class, 
                () -> transactionService.getTransactionById(transactionId));
    }
    
    @Test
    void testGetTotalRefundedAmount() {
        // Arrange
        UUID orderId = UUID.randomUUID();
        BigDecimal expectedRefunded = new BigDecimal("50.00");
        when(transactionRepository.getTotalRefundedAmount(orderId)).thenReturn(expectedRefunded);
        
        // Act
        BigDecimal result = transactionService.getTotalRefundedAmount(orderId);
        
        // Assert
        assertNotNull(result);
        assertEquals(expectedRefunded, result);
        verify(transactionRepository).getTotalRefundedAmount(orderId);
    }
}

