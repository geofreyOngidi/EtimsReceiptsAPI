package com.taxscanner.api.service;

import com.taxscanner.api.repository.OtpCodeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;   // add this import

import java.time.LocalDateTime;

@Component
public class OtpCleanupTask {

    private static final Logger log = LoggerFactory.getLogger(OtpCleanupTask.class);

    private final OtpCodeRepository otpCodeRepository;

    public OtpCleanupTask(OtpCodeRepository otpCodeRepository) {
        this.otpCodeRepository = otpCodeRepository;
    }

    @Scheduled(fixedRate = 30, timeUnit = java.util.concurrent.TimeUnit.MINUTES)
    @Transactional   // <-- add this
    public void purgeExpired() {
        int deleted = otpCodeRepository.deleteExpiredBefore(LocalDateTime.now().minusHours(1));
        if (deleted > 0) {
            log.debug("Purged {} expired OTP codes", deleted);
        }
    }
}