package com.hackathon.frauddetection.dto;

import com.hackathon.frauddetection.model.Payment;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RiskAssessment {

    private Payment.RiskLevel riskLevel;
    private Integer riskScore;
    private List<String> flags;
    private Long coolingOffPeriodSeconds;
    private Boolean requiresApproval;
    private String recommendation;
}
