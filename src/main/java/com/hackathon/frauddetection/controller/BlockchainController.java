package com.hackathon.frauddetection.controller;

import com.hackathon.frauddetection.service.BlockchainService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/blockchain")
@RequiredArgsConstructor
@Tag(name = "Blockchain", description = "APIs for blockchain connection and status")
public class BlockchainController {

    private final BlockchainService blockchainService;

    @Value("${blockchain.service.url}")
    private String blockchainServiceUrl;

    @GetMapping("/status")
    @Operation(summary = "Check blockchain connection", description = "Verify connection to Java Blockchain Service")
    public ResponseEntity<Map<String, Object>> getBlockchainStatus() {
        Map<String, Object> status = new HashMap<>();

        boolean isConnected = blockchainService.isConnected();
        Map<String, Object> info = blockchainService.getBlockchainInfo();

        status.put("connected", isConnected);
        status.put("blockchainServiceUrl", blockchainServiceUrl);
        status.put("status", isConnected ? "CONNECTED" : "DISCONNECTED");
        status.putAll(info);

        return ResponseEntity.ok(status);
    }

    @GetMapping("/balance/{address}")
    @Operation(summary = "Get account balance", description = "Get ETH balance for a specific address")
    public ResponseEntity<Map<String, Object>> getBalance(@PathVariable String address) {
        BigDecimal balance = blockchainService.getBalance(address);

        Map<String, Object> response = new HashMap<>();
        response.put("address", address);
        response.put("balance", balance);
        response.put("unit", "ETH");

        return ResponseEntity.ok(response);
    }
}
