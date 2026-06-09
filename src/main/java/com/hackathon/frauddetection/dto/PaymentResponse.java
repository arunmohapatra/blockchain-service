package com.hackathon.frauddetection.dto;

import com.hackathon.frauddetection.model.Payment;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentResponse {

    private Long id;
    private Long blockchainPaymentId;
    private String transactionHash;
    private String senderAddress;
    private String recipientAddress;
    private BigDecimal amount;
    private Integer riskScore;
    private Payment.RiskLevel riskLevel;
    private Payment.PaymentStatus status;
    private List<String> flagReasons;
    private Boolean requiresApproval;
    private Long coolingOffPeriodSeconds;
    private Long remainingCoolOffSeconds;
    private LocalDateTime releaseTime;
    private LocalDateTime createdAt;
    private String message;
}
