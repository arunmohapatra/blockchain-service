package com.hackathon.frauddetection.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Configuration
public class Web3Config {

    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}
