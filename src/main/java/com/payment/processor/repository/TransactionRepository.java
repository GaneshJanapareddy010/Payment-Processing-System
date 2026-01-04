package com.payment.processor.repository;

import com.payment.processor.entity.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, UUID> {
    Optional<Transaction> findByGatewayTransactionId(String gatewayTransactionId);
    List<Transaction> findByOrderId(UUID orderId);
    List<Transaction> findByOriginalTransactionId(UUID originalTransactionId);
    
    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t " +
           "WHERE t.order.id = :orderId AND t.transactionType = 'REFUND' AND t.status = 'COMPLETED'")
    BigDecimal getTotalRefundedAmount(@Param("orderId") UUID orderId);
}

