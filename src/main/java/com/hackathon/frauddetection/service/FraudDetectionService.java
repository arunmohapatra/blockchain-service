package com.hackathon.frauddetection.service;

import com.hackathon.frauddetection.dto.PaymentRequest;
import com.hackathon.frauddetection.dto.RiskAssessment;
import com.hackathon.frauddetection.model.Payment;
import com.hackathon.frauddetection.model.UserProfile;
import com.hackathon.frauddetection.repository.PaymentRepository;
import com.hackathon.frauddetection.repository.UserProfileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class FraudDetectionService {

    private final PaymentRepository paymentRepository;
    private final UserProfileRepository userProfileRepository;

    @Value("${fraud-detection.rules.large-amount-threshold}")
    private BigDecimal largeAmountThreshold;

    @Value("${fraud-detection.rules.high-velocity-count}")
    private Integer highVelocityCount;

    @Value("${fraud-detection.rules.high-velocity-window-hours}")
    private Integer highVelocityWindowHours;

    @Value("${fraud-detection.rules.unusual-time-start}")
    private Integer unusualTimeStart;

    @Value("${fraud-detection.rules.unusual-time-end}")
    private Integer unusualTimeEnd;

    @Value("${fraud-detection.risk-scores.large-amount}")
    private Integer largeAmountScore;

    @Value("${fraud-detection.risk-scores.new-payee}")
    private Integer newPayeeScore;

    @Value("${fraud-detection.risk-scores.high-velocity}")
    private Integer highVelocityScore;

    @Value("${fraud-detection.risk-scores.unusual-time}")
    private Integer unusualTimeScore;

    @Value("${fraud-detection.risk-scores.blacklisted-recipient}")
    private Integer blacklistedRecipientScore;

    @Value("${fraud-detection.risk-scores.suspicious-recipient}")
    private Integer suspiciousRecipientScore;

    public RiskAssessment assessRisk(PaymentRequest paymentRequest) {
        int riskScore = 0;
        List<String> flags = new ArrayList<>();

        log.info("Assessing risk for payment from {} to {} amount {}",
                paymentRequest.getSenderAddress(),
                paymentRequest.getRecipientAddress(),
                paymentRequest.getAmount());

        // Rule 1: Large amount check
        if (paymentRequest.getAmount().compareTo(largeAmountThreshold) > 0) {
            riskScore += largeAmountScore;
            flags.add("LARGE_AMOUNT");
            log.debug("Large amount detected: {}", paymentRequest.getAmount());
        }

        // Rule 2: New payee check
        if (isNewPayee(paymentRequest.getSenderAddress(), paymentRequest.getRecipientAddress())) {
            riskScore += newPayeeScore;
            flags.add("NEW_PAYEE");
            log.debug("New payee detected");
        }

        // Rule 3: Velocity check
        Long recentTransactionCount = paymentRepository.countRecentPaymentsByAddress(
                paymentRequest.getSenderAddress(),
                LocalDateTime.now().minusHours(highVelocityWindowHours)
        );

        if (recentTransactionCount >= highVelocityCount) {
            riskScore += highVelocityScore;
            flags.add("HIGH_VELOCITY");
            log.debug("High velocity detected: {} transactions in last {} hours",
                    recentTransactionCount, highVelocityWindowHours);
        }

        // Rule 4: Unusual time check
        if (isUnusualTime()) {
            riskScore += unusualTimeScore;
            flags.add("UNUSUAL_TIME");
            log.debug("Unusual time detected");
        }

        // Rule 5: Blacklisted recipient check
        UserProfile recipientProfile = userProfileRepository
                .findByWalletAddress(paymentRequest.getRecipientAddress())
                .orElse(null);

        if (recipientProfile != null) {
            if (recipientProfile.getIsBlacklisted()) {
                riskScore += blacklistedRecipientScore;
                flags.add("BLACKLISTED_RECIPIENT");
                log.warn("Blacklisted recipient detected: {}", paymentRequest.getRecipientAddress());
            } else if (recipientProfile.getFraudScore() > 50) {
                riskScore += suspiciousRecipientScore;
                flags.add("SUSPICIOUS_RECIPIENT");
                log.debug("Suspicious recipient detected with fraud score: {}",
                        recipientProfile.getFraudScore());
            }
        }

        // Rule 6: First-time sender
        UserProfile senderProfile = userProfileRepository
                .findByWalletAddress(paymentRequest.getSenderAddress())
                .orElse(null);

        if (senderProfile == null || senderProfile.getTotalTransactions() == 0) {
            riskScore += 15;
            flags.add("FIRST_TIME_SENDER");
            log.debug("First-time sender detected");
        }

        Payment.RiskLevel riskLevel = calculateRiskLevel(riskScore);
        Long coolingOffPeriod = determineCoolingOffPeriod(riskLevel);
        Boolean requiresApproval = requiresApproval(riskLevel);

        String recommendation = generateRecommendation(riskLevel, flags);

        log.info("Risk assessment complete - Score: {}, Level: {}, Flags: {}",
                riskScore, riskLevel, flags);

        return RiskAssessment.builder()
                .riskScore(riskScore)
                .riskLevel(riskLevel)
                .flags(flags)
                .coolingOffPeriodSeconds(coolingOffPeriod)
                .requiresApproval(requiresApproval)
                .recommendation(recommendation)
                .build();
    }

    private boolean isNewPayee(String senderAddress, String recipientAddress) {
        return !paymentRepository.hasTransactionHistory(senderAddress, recipientAddress);
    }

    private boolean isUnusualTime() {
        LocalTime now = LocalTime.now();
        LocalTime unusualStart = LocalTime.of(unusualTimeStart, 0);
        LocalTime unusualEnd = LocalTime.of(unusualTimeEnd, 0);

        if (unusualStart.isAfter(unusualEnd)) {
            // Overnight period (e.g., 23:00 to 06:00)
            return now.isAfter(unusualStart) || now.isBefore(unusualEnd);
        } else {
            return now.isAfter(unusualStart) && now.isBefore(unusualEnd);
        }
    }

    private Payment.RiskLevel calculateRiskLevel(int riskScore) {
        if (riskScore < 30) {
            return Payment.RiskLevel.LOW;
        } else if (riskScore < 60) {
            return Payment.RiskLevel.MEDIUM;
        } else if (riskScore < 80) {
            return Payment.RiskLevel.HIGH;
        } else {
            return Payment.RiskLevel.CRITICAL;
        }
    }

    private Long determineCoolingOffPeriod(Payment.RiskLevel riskLevel) {
        return switch (riskLevel) {
            case LOW -> 0L;           // Immediate
            case MEDIUM -> 300L;      // 5 minutes
            case HIGH -> 1800L;       // 30 minutes
            case CRITICAL -> 3600L;   // 1 hour
        };
    }

    private Boolean requiresApproval(Payment.RiskLevel riskLevel) {
        return riskLevel == Payment.RiskLevel.HIGH || riskLevel == Payment.RiskLevel.CRITICAL;
    }

    private String generateRecommendation(Payment.RiskLevel riskLevel, List<String> flags) {
        return switch (riskLevel) {
            case LOW -> "Transaction appears safe. Proceed with payment.";
            case MEDIUM -> "Moderate risk detected. Review transaction during 5-minute cooling-off period.";
            case HIGH -> "High risk detected. Manual approval required. Consider contacting customer.";
            case CRITICAL -> "Critical risk! Payment blocked. Immediate investigation required.";
        };
    }
}
