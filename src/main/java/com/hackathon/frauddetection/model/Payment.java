package com.hackathon.frauddetection.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payments")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "blockchain_payment_id")
    private Long blockchainPaymentId;

    @Column(name = "transaction_hash")
    private String transactionHash;

    @Column(name = "sender_address", nullable = false)
    private String senderAddress;

    @Column(name = "recipient_address", nullable = false)
    private String recipientAddress;

    @Column(name = "amount", nullable = false, precision = 18, scale = 2)
    private BigDecimal amount;

    @Column(name = "risk_score")
    private Integer riskScore;

    @Enumerated(EnumType.STRING)
    @Column(name = "risk_level")
    private RiskLevel riskLevel;

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    private PaymentStatus status;

    @Column(name = "flag_reasons", length = 1000)
    private String flagReasons;

    @Column(name = "requires_approval")
    private Boolean requiresApproval;

    @Column(name = "cooling_off_period_seconds")
    private Long coolingOffPeriodSeconds;

    @Column(name = "release_time")
    private LocalDateTime releaseTime;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public enum RiskLevel {
        LOW, MEDIUM, HIGH, CRITICAL
    }

    public enum PaymentStatus {
        PENDING, COOLING_OFF, APPROVED, REJECTED, COMPLETED, CANCELLED, FAILED
    }
}
