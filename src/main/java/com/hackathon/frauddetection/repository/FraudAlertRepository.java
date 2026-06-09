package com.hackathon.frauddetection.repository;

import com.hackathon.frauddetection.model.FraudAlert;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FraudAlertRepository extends JpaRepository<FraudAlert, Long> {

    List<FraudAlert> findByIsAcknowledged(Boolean isAcknowledged);

    List<FraudAlert> findBySeverity(String severity);

    List<FraudAlert> findByPaymentId(Long paymentId);
}
