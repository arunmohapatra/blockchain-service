package com.hackathon.frauddetection.controller;

import com.hackathon.frauddetection.model.Payment;
import com.hackathon.frauddetection.repository.FraudAlertRepository;
import com.hackathon.frauddetection.repository.PaymentRepository;
import com.hackathon.frauddetection.repository.UserProfileRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
@Tag(name = "Dashboard", description = "APIs for dashboard statistics and metrics")
public class DashboardController {

    private final PaymentRepository paymentRepository;
    private final FraudAlertRepository fraudAlertRepository;
    private final UserProfileRepository userProfileRepository;

    @GetMapping("/stats")
    @Operation(summary = "Get dashboard statistics", description = "Retrieve overall system statistics")
    public ResponseEntity<Map<String, Object>> getDashboardStats() {
        Map<String, Object> stats = new HashMap<>();

        // Total payments
        long totalPayments = paymentRepository.count();
        stats.put("totalPayments", totalPayments);

        // Payments by status
        Map<String, Long> statusCounts = new HashMap<>();
        for (Payment.PaymentStatus status : Payment.PaymentStatus.values()) {
            long count = paymentRepository.findByStatus(status).size();
            statusCounts.put(status.name(), count);
        }
        stats.put("paymentsByStatus", statusCounts);

        // Payments by risk level
        Map<String, Long> riskCounts = new HashMap<>();
        for (Payment.RiskLevel riskLevel : Payment.RiskLevel.values()) {
            long count = paymentRepository.findByRiskLevel(riskLevel).size();
            riskCounts.put(riskLevel.name(), count);
        }
        stats.put("paymentsByRiskLevel", riskCounts);

        // Total fraud alerts
        long totalAlerts = fraudAlertRepository.count();
        stats.put("totalFraudAlerts", totalAlerts);

        // Unacknowledged alerts
        long unacknowledgedAlerts = fraudAlertRepository.findByIsAcknowledged(false).size();
        stats.put("unacknowledgedAlerts", unacknowledgedAlerts);

        // Total users
        long totalUsers = userProfileRepository.count();
        stats.put("totalUsers", totalUsers);

        // Blocked amount (estimated)
        List<Payment> rejectedPayments = paymentRepository.findByStatus(Payment.PaymentStatus.REJECTED);
        BigDecimal blockedAmount = rejectedPayments.stream()
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        stats.put("blockedFraudAmount", blockedAmount);

        // Recent 24h statistics
        LocalDateTime last24h = LocalDateTime.now().minusHours(24);
        List<Payment> recent24hPayments = paymentRepository.findAll().stream()
                .filter(p -> p.getCreatedAt().isAfter(last24h))
                .toList();
        stats.put("paymentsLast24h", recent24hPayments.size());

        // Prevention rate calculation
        long flaggedPayments = paymentRepository.findAll().stream()
                .filter(p -> p.getRiskLevel() != Payment.RiskLevel.LOW)
                .count();
        double preventionRate = totalPayments > 0 ? (double) flaggedPayments / totalPayments * 100 : 0;
        stats.put("fraudPreventionRate", String.format("%.2f%%", preventionRate));

        return ResponseEntity.ok(stats);
    }

    @GetMapping("/recent-alerts")
    @Operation(summary = "Get recent fraud alerts", description = "Retrieve the most recent fraud alerts")
    public ResponseEntity<?> getRecentAlerts() {
        var alerts = fraudAlertRepository.findAll().stream()
                .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
                .limit(10)
                .toList();
        return ResponseEntity.ok(alerts);
    }

    @GetMapping("/high-risk-payments")
    @Operation(summary = "Get high-risk payments", description = "Retrieve payments flagged as high or critical risk")
    public ResponseEntity<?> getHighRiskPayments() {
        var highRisk = paymentRepository.findByRiskLevel(Payment.RiskLevel.HIGH);
        var criticalRisk = paymentRepository.findByRiskLevel(Payment.RiskLevel.CRITICAL);

        Map<String, Object> result = new HashMap<>();
        result.put("highRisk", highRisk);
        result.put("criticalRisk", criticalRisk);
        result.put("totalHighRisk", highRisk.size() + criticalRisk.size());

        return ResponseEntity.ok(result);
    }
}
