package com.debrixa.repository;

import com.debrixa.entity.PhoneOtpCode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PhoneOtpCodeRepository extends JpaRepository<PhoneOtpCode, Long> {
    Optional<PhoneOtpCode> findFirstByPhoneOrderByCreatedAtDesc(String phone);
}
