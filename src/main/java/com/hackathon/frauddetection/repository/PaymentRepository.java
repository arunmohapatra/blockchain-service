package com.hackathon.frauddetection.repository;

import com.hackathon.frauddetection.model.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByBlockchainPaymentId(Long blockchainPaymentId);

    List<Payment> findBySenderAddress(String senderAddress);

    List<Payment> findByRecipientAddress(String recipientAddress);

    List<Payment> findByStatus(Payment.PaymentStatus status);

    List<Payment> findByRiskLevel(Payment.RiskLevel riskLevel);

    @Query("SELECT p FROM Payment p WHERE p.senderAddress = :address " +
           "AND p.createdAt >= :since ORDER BY p.createdAt DESC")
    List<Payment> findRecentPaymentsByAddress(
        @Param("address") String address,
        @Param("since") LocalDateTime since
    );

    @Query("SELECT COUNT(p) FROM Payment p WHERE p.senderAddress = :address " +
           "AND p.createdAt >= :since")
    Long countRecentPaymentsByAddress(
        @Param("address") String address,
        @Param("since") LocalDateTime since
    );

    @Query("SELECT CASE WHEN COUNT(p) > 0 THEN true ELSE false END " +
           "FROM Payment p WHERE p.senderAddress = :senderAddress " +
           "AND p.recipientAddress = :recipientAddress")
    Boolean hasTransactionHistory(
        @Param("senderAddress") String senderAddress,
        @Param("recipientAddress") String recipientAddress
    );
}
