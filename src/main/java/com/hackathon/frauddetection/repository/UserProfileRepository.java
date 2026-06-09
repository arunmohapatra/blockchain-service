package com.hackathon.frauddetection.repository;

import com.hackathon.frauddetection.model.UserProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserProfileRepository extends JpaRepository<UserProfile, Long> {

    Optional<UserProfile> findByWalletAddress(String walletAddress);

    Boolean existsByWalletAddress(String walletAddress);
}
