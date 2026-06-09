package com.hackathon.frauddetection.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "user_profiles")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "wallet_address", unique = true, nullable = false)
    private String walletAddress;

    @Column(name = "user_name")
    private String userName;

    @Column(name = "total_transactions")
    private Integer totalTransactions;

    @Column(name = "flagged_transactions")
    private Integer flaggedTransactions;

    @Column(name = "is_trusted")
    private Boolean isTrusted;

    @Column(name = "is_blacklisted")
    private Boolean isBlacklisted;

    @Column(name = "fraud_score")
    private Integer fraudScore;

    @Column(name = "last_transaction_time")
    private LocalDateTime lastTransactionTime;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        totalTransactions = 0;
        flaggedTransactions = 0;
        isTrusted = false;
        isBlacklisted = false;
        fraudScore = 0;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
