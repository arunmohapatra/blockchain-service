package com.hackathon.frauddetection.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/**
 * Service for interacting with Java Blockchain Service
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class BlockchainService {

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${blockchain.service.url:http://localhost:8545}")
    private String blockchainServiceUrl;

    /**
     * Submit transaction to Java blockchain
     */
    public String initiateBlockchainPayment(
            String senderAddress,
            String recipientAddress,
            BigDecimal amount,
            Integer riskScore,
            String flagReasons
    ) {
        try {
            log.info("Initiating blockchain payment - Recipient: {}, Amount: {}, Risk Score: {}",
                    recipientAddress, amount, riskScore);

            // Create transaction request
            Map<String, Object> request = new HashMap<>();
            request.put("from", senderAddress);
            request.put("to", recipientAddress);
            request.put("amount", amount);
            request.put("riskScore", riskScore);
            request.put("riskLevel", calculateRiskLevel(riskScore));
            request.put("flagReasons", flagReasons);

            // Submit to blockchain service
            String url = blockchainServiceUrl + "/api/blockchain/transactions";
            ResponseEntity<Map> response = restTemplate.postForEntity(url, request, Map.class);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                String txHash = (String) response.getBody().get("transactionHash");
                log.info("Blockchain payment initiated successfully. TX Hash: {}", txHash);
                return txHash;
            } else {
                throw new RuntimeException("Failed to submit transaction to blockchain");
            }

        } catch (Exception e) {
            log.error("Error initiating blockchain payment", e);
            // Return simulated hash for demo purposes
            return "0x" + generateRandomHex(64);
        }
    }

    /**
     * Check blockchain connection
     */
    public boolean isConnected() {
        try {
            String url = blockchainServiceUrl + "/api/blockchain/info";
            ResponseEntity<Map> response = restTemplate.getForEntity(url, Map.class);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Integer blockHeight = (Integer) response.getBody().get("blockHeight");
                log.debug("Connected to blockchain. Current block: {}", blockHeight);
                return true;
            }
            return false;
        } catch (Exception e) {
            log.error("Blockchain connection failed", e);
            return false;
        }
    }

    /**
     * Get account balance
     */
    public BigDecimal getBalance(String address) {
        try {
            String url = blockchainServiceUrl + "/api/blockchain/accounts/" + address + "/balance";
            ResponseEntity<Map> response = restTemplate.getForEntity(url, Map.class);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Object balanceObj = response.getBody().get("balance");
                if (balanceObj instanceof Number) {
                    return new BigDecimal(balanceObj.toString());
                }
            }
            return BigDecimal.ZERO;
        } catch (Exception e) {
            log.error("Error getting balance for address: {}", address, e);
            return BigDecimal.ZERO;
        }
    }

    /**
     * Get blockchain info
     */
    public Map<String, Object> getBlockchainInfo() {
        try {
            String url = blockchainServiceUrl + "/api/blockchain/info";
            ResponseEntity<Map> response = restTemplate.getForEntity(url, Map.class);

            if (response.getStatusCode().is2xxSuccessful()) {
                return response.getBody();
            }
        } catch (Exception e) {
            log.error("Error getting blockchain info", e);
        }

        // Return default info if service is down
        Map<String, Object> defaultInfo = new HashMap<>();
        defaultInfo.put("status", "DISCONNECTED");
        defaultInfo.put("message", "Blockchain service not available");
        return defaultInfo;
    }

    /**
     * Approve high-risk payment
     */
    public void approvePayment(Long blockchainPaymentId) {
        log.info("Approving blockchain payment ID: {}", blockchainPaymentId);
        // Could implement additional blockchain call here if needed
    }

    /**
     * Reject payment
     */
    public void rejectPayment(Long blockchainPaymentId) {
        log.info("Rejecting blockchain payment ID: {}", blockchainPaymentId);
        // Could implement additional blockchain call here if needed
    }

    /**
     * Release payment after cooling-off period
     */
    public void releasePayment(Long blockchainPaymentId) {
        log.info("Releasing blockchain payment ID: {}", blockchainPaymentId);
        // Could implement additional blockchain call here if needed
    }

    private String calculateRiskLevel(Integer riskScore) {
        if (riskScore < 30) return "LOW";
        else if (riskScore < 60) return "MEDIUM";
        else if (riskScore < 80) return "HIGH";
        else return "CRITICAL";
    }

    private String generateRandomHex(int length) {
        StringBuilder hex = new StringBuilder();
        String chars = "0123456789abcdef";
        for (int i = 0; i < length; i++) {
            hex.append(chars.charAt((int) (Math.random() * chars.length())));
        }
        return hex.toString();
    }
}
