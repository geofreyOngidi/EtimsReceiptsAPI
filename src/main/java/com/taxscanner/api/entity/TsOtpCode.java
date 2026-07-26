package com.taxscanner.api.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * ts_otp_codes — new table (see V2 migration), not part of the WhatsApp
 * bot's schema. The bot trusts a WhatsApp number the moment it texts in;
 * the web login flow needs an explicit "prove you control this number"
 * step, since a browser session isn't WhatsApp itself.
 */
@Entity
@Table(name = "ts_otp_codes")
@Getter
@Setter
@NoArgsConstructor
public class TsOtpCode {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "phone_number", nullable = false, length = 20)
    private String phoneNumber;

    /** BCrypt hash of the 6-digit code — never store OTPs in plaintext. */
    @Column(name = "code_hash", nullable = false)
    private String codeHash;

    @Column(name = "expires_on", nullable = false)
    private LocalDateTime expiresOn;

    @Column(name = "consumed", nullable = false)
    private boolean consumed = false;

    @Column(name = "created_on", nullable = false)
    private LocalDateTime createdOn;

    @PrePersist
    void onCreate() {
        this.createdOn = LocalDateTime.now();
    }
}
