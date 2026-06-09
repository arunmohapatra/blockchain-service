package com.hackathon.frauddetection;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class FraudDetectionApplication {

    public static void main(String[] args) {
        SpringApplication.run(FraudDetectionApplication.class, args);
        System.out.println("\n" +
                "=======================================================\n" +
                "  Blockchain Fraud Detection System Started\n" +
                "  Swagger UI: http://localhost:8080/swagger-ui.html\n" +
                "  H2 Console: http://localhost:8080/h2-console\n" +
                "=======================================================\n");
    }
}
