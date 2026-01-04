package com.payment.processor.service;

import com.payment.processor.entity.Order;
import com.payment.processor.entity.Transaction;
import com.payment.processor.entity.TransactionStatus;
import com.payment.processor.entity.TransactionType;
import com.payment.processor.exception.TransactionNotFoundException;
import com.payment.processor.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class TransactionService {
    
    private final TransactionRepository transactionRepository;
    
    @Transactional
    public Transaction createTransaction(Order order, TransactionType type, BigDecimal amount, 
                                        String currency, String paymentMethod) {
        Transaction transaction = Transaction.builder()
                .order(order)
                .transactionType(type)
                .status(TransactionStatus.PENDING)
                .amount(amount)
                .currency(currency != null ? currency : "USD")
                .paymentMethod(paymentMethod)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        
        return transactionRepository.save(transaction);
    }
    
    @Transactional
    public Transaction updateTransactionStatus(UUID transactionId, TransactionStatus status, 
                                              String gatewayTransactionId, String errorCode, 
                                              String errorMessage) {
        Transaction transaction = getTransactionById(transactionId);
        transaction.setStatus(status);
        transaction.setUpdatedAt(LocalDateTime.now());
        
        if (gatewayTransactionId != null) {
            transaction.setGatewayTransactionId(gatewayTransactionId);
        }
        
        if (errorCode != null) {
            transaction.setErrorCode(errorCode);
        }
        
        if (errorMessage != null) {
            transaction.setErrorMessage(errorMessage);
        }
        
        return transactionRepository.save(transaction);
    }
    
    @Transactional
    public Transaction createLinkedTransaction(Order order, TransactionType type, BigDecimal amount,
                                             String currency, Transaction originalTransaction) {
        Transaction transaction = Transaction.builder()
                .order(order)
                .transactionType(type)
                .status(TransactionStatus.PENDING)
                .amount(amount)
                .currency(currency != null ? currency : "USD")
                .originalTransaction(originalTransaction)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        
        return transactionRepository.save(transaction);
    }
    
    public Transaction getTransactionById(UUID transactionId) {
        return transactionRepository.findById(transactionId)
                .orElseThrow(() -> new TransactionNotFoundException(transactionId));
    }
    
    public BigDecimal getTotalRefundedAmount(UUID orderId) {
        return transactionRepository.getTotalRefundedAmount(orderId);
    }
}

