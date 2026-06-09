package com.hackathon.frauddetection.service;

import com.hackathon.frauddetection.dto.PaymentRequest;
import com.hackathon.frauddetection.dto.PaymentResponse;
import com.hackathon.frauddetection.dto.RiskAssessment;
import com.hackathon.frauddetection.model.FraudAlert;
import com.hackathon.frauddetection.model.Payment;
import com.hackathon.frauddetection.model.UserProfile;
import com.hackathon.frauddetection.repository.FraudAlertRepository;
import com.hackathon.frauddetection.repository.PaymentRepository;
import com.hackathon.frauddetection.repository.UserProfileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final UserProfileRepository userProfileRepository;
    private final FraudAlertRepository fraudAlertRepository;
    private final FraudDetectionService fraudDetectionService;
    private final BlockchainService blockchainService;

    @Transactional
    public PaymentResponse processPayment(PaymentRequest request) {
        log.info("Processing payment request: {}", request);

        // Step 1: Assess fraud risk
        RiskAssessment riskAssessment = fraudDetectionService.assessRisk(request);

        // Step 2: Create payment record
        Payment payment = createPaymentRecord(request, riskAssessment);

        // Step 3: Submit to blockchain
        String transactionHash = blockchainService.initiateBlockchainPayment(
                request.getSenderAddress(),
                request.getRecipientAddress(),
                request.getAmount(),
                riskAssessment.getRiskScore(),
                String.join(",", riskAssessment.getFlags())
        );

        payment.setTransactionHash(transactionHash);
        payment.setBlockchainPaymentId(generateMockBlockchainId()); // In production, extract from blockchain event
        payment = paymentRepository.save(payment);

        // Step 4: Create fraud alert if necessary
        if (riskAssessment.getRiskLevel() != Payment.RiskLevel.LOW) {
            createFraudAlert(payment, riskAssessment);
        }

        // Step 5: Update user profiles
        updateUserProfiles(request, riskAssessment);

        log.info("Payment processed successfully. Payment ID: {}, Risk Level: {}",
                payment.getId(), payment.getRiskLevel());

        return buildPaymentResponse(payment, riskAssessment);
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPaymentStatus(Long paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new RuntimeException("Payment not found: " + paymentId));

        return buildPaymentResponse(payment, null);
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> getAllPayments() {
        return paymentRepository.findAll().stream()
                .map(payment -> buildPaymentResponse(payment, null))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> getPaymentsBySender(String senderAddress) {
        return paymentRepository.findBySenderAddress(senderAddress).stream()
                .map(payment -> buildPaymentResponse(payment, null))
                .collect(Collectors.toList());
    }

    @Transactional
    public PaymentResponse approvePayment(Long paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new RuntimeException("Payment not found: " + paymentId));

        if (payment.getStatus() != Payment.PaymentStatus.PENDING) {
            throw new RuntimeException("Payment is not in pending status");
        }

        payment.setStatus(Payment.PaymentStatus.APPROVED);
        payment = paymentRepository.save(payment);

        // Notify blockchain
        if (payment.getBlockchainPaymentId() != null) {
            blockchainService.approvePayment(payment.getBlockchainPaymentId());
        }

        log.info("Payment approved: {}", paymentId);
        return buildPaymentResponse(payment, null);
    }

    @Transactional
    public PaymentResponse rejectPayment(Long paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new RuntimeException("Payment not found: " + paymentId));

        if (payment.getStatus() == Payment.PaymentStatus.COMPLETED) {
            throw new RuntimeException("Cannot reject completed payment");
        }

        payment.setStatus(Payment.PaymentStatus.REJECTED);
        payment = paymentRepository.save(payment);

        // Notify blockchain
        if (payment.getBlockchainPaymentId() != null) {
            blockchainService.rejectPayment(payment.getBlockchainPaymentId());
        }

        log.info("Payment rejected: {}", paymentId);
        return buildPaymentResponse(payment, null);
    }

    private Payment createPaymentRecord(PaymentRequest request, RiskAssessment riskAssessment) {
        Payment.PaymentStatus initialStatus;

        if (riskAssessment.getRiskLevel() == Payment.RiskLevel.LOW) {
            initialStatus = Payment.PaymentStatus.APPROVED;
        } else if (riskAssessment.getRequiresApproval()) {
            initialStatus = Payment.PaymentStatus.PENDING;
        } else {
            initialStatus = Payment.PaymentStatus.COOLING_OFF;
        }

        LocalDateTime releaseTime = LocalDateTime.now()
                .plusSeconds(riskAssessment.getCoolingOffPeriodSeconds());

        return Payment.builder()
                .senderAddress(request.getSenderAddress())
                .recipientAddress(request.getRecipientAddress())
                .amount(request.getAmount())
                .riskScore(riskAssessment.getRiskScore())
                .riskLevel(riskAssessment.getRiskLevel())
                .status(initialStatus)
                .flagReasons(String.join(",", riskAssessment.getFlags()))
                .requiresApproval(riskAssessment.getRequiresApproval())
                .coolingOffPeriodSeconds(riskAssessment.getCoolingOffPeriodSeconds())
                .releaseTime(releaseTime)
                .build();
    }

    private void createFraudAlert(Payment payment, RiskAssessment riskAssessment) {
        String severity = switch (riskAssessment.getRiskLevel()) {
            case MEDIUM -> "MEDIUM";
            case HIGH -> "HIGH";
            case CRITICAL -> "CRITICAL";
            default -> "LOW";
        };

        FraudAlert alert = FraudAlert.builder()
                .payment(payment)
                .alertType("FRAUD_RISK_DETECTED")
                .severity(severity)
                .description(riskAssessment.getRecommendation())
                .riskFactors(String.join(", ", riskAssessment.getFlags()))
                .recommendedAction(riskAssessment.getRequiresApproval() ?
                        "MANUAL_APPROVAL_REQUIRED" : "MONITOR_TRANSACTION")
                .build();

        fraudAlertRepository.save(alert);
        log.info("Fraud alert created for payment ID: {}", payment.getId());
    }

    private void updateUserProfiles(PaymentRequest request, RiskAssessment riskAssessment) {
        // Update sender profile
        UserProfile sender = userProfileRepository
                .findByWalletAddress(request.getSenderAddress())
                .orElse(UserProfile.builder()
                        .walletAddress(request.getSenderAddress())
                        .totalTransactions(0)
                        .flaggedTransactions(0)
                        .isTrusted(false)
                        .isBlacklisted(false)
                        .fraudScore(0)
                        .build());

        sender.setTotalTransactions((sender.getTotalTransactions() != null ? sender.getTotalTransactions() : 0) + 1);
        if (riskAssessment.getRiskLevel() != Payment.RiskLevel.LOW) {
            sender.setFlaggedTransactions((sender.getFlaggedTransactions() != null ? sender.getFlaggedTransactions() : 0) + 1);
        }
        sender.setLastTransactionTime(LocalDateTime.now());
        userProfileRepository.save(sender);

        // Update recipient profile if exists
        userProfileRepository.findByWalletAddress(request.getRecipientAddress())
                .ifPresent(recipient -> {
                    recipient.setTotalTransactions((recipient.getTotalTransactions() != null ? recipient.getTotalTransactions() : 0) + 1);
                    userProfileRepository.save(recipient);
                });
    }

    private PaymentResponse buildPaymentResponse(Payment payment, RiskAssessment riskAssessment) {
        Long remainingCoolOff = 0L;
        if (payment.getReleaseTime() != null) {
            Duration duration = Duration.between(LocalDateTime.now(), payment.getReleaseTime());
            remainingCoolOff = Math.max(0, duration.getSeconds());
        }

        String message = generateResponseMessage(payment);

        List<String> flags = payment.getFlagReasons() != null ?
                Arrays.asList(payment.getFlagReasons().split(",")) : List.of();

        return PaymentResponse.builder()
                .id(payment.getId())
                .blockchainPaymentId(payment.getBlockchainPaymentId())
                .transactionHash(payment.getTransactionHash())
                .senderAddress(payment.getSenderAddress())
                .recipientAddress(payment.getRecipientAddress())
                .amount(payment.getAmount())
                .riskScore(payment.getRiskScore())
                .riskLevel(payment.getRiskLevel())
                .status(payment.getStatus())
                .flagReasons(flags)
                .requiresApproval(payment.getRequiresApproval())
                .coolingOffPeriodSeconds(payment.getCoolingOffPeriodSeconds())
                .remainingCoolOffSeconds(remainingCoolOff)
                .releaseTime(payment.getReleaseTime())
                .createdAt(payment.getCreatedAt())
                .message(message)
                .build();
    }

    private String generateResponseMessage(Payment payment) {
        return switch (payment.getRiskLevel()) {
            case LOW -> "Payment approved and processed immediately.";
            case MEDIUM -> "Payment flagged as medium risk. " +
                    "Cooling-off period: " + payment.getCoolingOffPeriodSeconds() + " seconds.";
            case HIGH -> "Payment flagged as high risk. Manual approval required.";
            case CRITICAL -> "Payment flagged as critical risk. Transaction blocked for review.";
        };
    }

    private Long generateMockBlockchainId() {
        return System.currentTimeMillis() % 100000;
    }
}
