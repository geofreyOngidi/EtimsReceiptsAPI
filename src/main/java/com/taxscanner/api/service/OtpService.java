package com.taxscanner.api.service;

import com.taxscanner.api.entity.TsOtpCode;
import com.taxscanner.api.entity.TsUser;
import com.taxscanner.api.exception.NotFoundException;
import com.taxscanner.api.exception.UnauthorizedException;
import com.taxscanner.api.repository.OtpCodeRepository;
import com.taxscanner.api.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class OtpService {

    private final OtpCodeRepository otpCodeRepository;
    private final UserRepository userRepository;
    private final WhatsAppNotificationService notificationService;
    private final PasswordEncoder passwordEncoder;
    private final int codeLength;
    private final int expiryMinutes;
    private final SecureRandom random = new SecureRandom();

    public OtpService(
        OtpCodeRepository otpCodeRepository,
        UserRepository userRepository,
        WhatsAppNotificationService notificationService,
        PasswordEncoder passwordEncoder,
        @Value("${app.otp.length}") int codeLength,
        @Value("${app.otp.expiry-minutes}") int expiryMinutes
    ) {
        this.otpCodeRepository = otpCodeRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.passwordEncoder = passwordEncoder;
        this.codeLength = codeLength;
        this.expiryMinutes = expiryMinutes;
    }

    /**
     * The web login flow is for people who already exist in ts_users
     * (they registered via the WhatsApp bot first) — unlike the bot
     * itself, this endpoint does not create a new identity. See the API
     * contract §2.1 for the reasoning.
     */
    @Transactional
    public void sendOtp(String phone) {
        TsUser user = userRepository.findByPhoneNumber(phone)
            .orElseThrow(() -> new NotFoundException(
                "PHONE_NOT_REGISTERED",
                "This number isn't registered yet. Message \"Hi\" to our WhatsApp number to get started, then come back and log in here."
            ));

        otpCodeRepository.invalidateAllForPhone(phone);

        String code = generateCode();

        TsOtpCode otp = new TsOtpCode();
        otp.setPhoneNumber(phone);
        otp.setCodeHash(passwordEncoder.encode(code));
        otp.setExpiresOn(LocalDateTime.now().plusMinutes(expiryMinutes));
        otpCodeRepository.save(otp);

        String greetName = user.getFirstName() != null ? user.getFirstName() : user.displayName();
        String greeting = greetName.isBlank() ? "" : "Hi " + greetName + ", ";
        notificationService.send(phone, greeting + "your TaxScanner login code is " + code + ". It expires in " + expiryMinutes + " minutes.");
    }

    @Transactional
    public void verifyOtp(String phone, String code) {
        List<TsOtpCode> active = otpCodeRepository.findActiveCodes(phone, LocalDateTime.now());

        boolean matched = active.stream().anyMatch(otp -> passwordEncoder.matches(code, otp.getCodeHash()));
        if (!matched) {
            throw new UnauthorizedException("INVALID_OTP", "That code is incorrect or has expired. Request a new one and try again.");
        }

        otpCodeRepository.invalidateAllForPhone(phone);
    }

    private String generateCode() {
        StringBuilder sb = new StringBuilder(codeLength);
        for (int i = 0; i < codeLength; i++) {
            sb.append(random.nextInt(10));
        }
        return sb.toString();
    }
}
