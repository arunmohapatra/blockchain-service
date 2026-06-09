package com.hackathon.frauddetection.controller;

import com.hackathon.frauddetection.dto.PaymentRequest;
import com.hackathon.frauddetection.dto.PaymentResponse;
import com.hackathon.frauddetection.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Payment Management", description = "APIs for managing blockchain payments")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/initiate")
    @Operation(summary = "Initiate a new payment", description = "Submit a payment for fraud detection and blockchain processing")
    public ResponseEntity<PaymentResponse> initiatePayment(@Valid @RequestBody PaymentRequest request) {
        log.info("Received payment initiation request: {}", request);
        try {
            PaymentResponse response = paymentService.processPayment(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (Exception e) {
            log.error("Error processing payment", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/{paymentId}")
    @Operation(summary = "Get payment status", description = "Retrieve status and details of a specific payment")
    public ResponseEntity<PaymentResponse> getPaymentStatus(@PathVariable Long paymentId) {
        try {
            PaymentResponse response = paymentService.getPaymentStatus(paymentId);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error retrieving payment status", e);
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping
    @Operation(summary = "Get all payments", description = "Retrieve all payments in the system")
    public ResponseEntity<List<PaymentResponse>> getAllPayments() {
        List<PaymentResponse> payments = paymentService.getAllPayments();
        return ResponseEntity.ok(payments);
    }

    @GetMapping("/sender/{senderAddress}")
    @Operation(summary = "Get payments by sender", description = "Retrieve all payments from a specific sender address")
    public ResponseEntity<List<PaymentResponse>> getPaymentsBySender(@PathVariable String senderAddress) {
        List<PaymentResponse> payments = paymentService.getPaymentsBySender(senderAddress);
        return ResponseEntity.ok(payments);
    }

    @PostMapping("/{paymentId}/approve")
    @Operation(summary = "Approve payment", description = "Manually approve a high-risk payment")
    public ResponseEntity<PaymentResponse> approvePayment(@PathVariable Long paymentId) {
        try {
            PaymentResponse response = paymentService.approvePayment(paymentId);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error approving payment", e);
            return ResponseEntity.badRequest().build();
        }
    }

    @PostMapping("/{paymentId}/reject")
    @Operation(summary = "Reject payment", description = "Reject a suspicious payment")
    public ResponseEntity<PaymentResponse> rejectPayment(@PathVariable Long paymentId) {
        try {
            PaymentResponse response = paymentService.rejectPayment(paymentId);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error rejecting payment", e);
            return ResponseEntity.badRequest().build();
        }
    }
}
