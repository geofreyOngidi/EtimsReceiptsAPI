package com.taxscanner.api.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * ts_users — one row per phone number ("who is texting" / "who is
 * logged into the web app"). kra_pin/company_name/etc. are LEGACY fields
 * (whichever PIN this phone verified first) kept for backward
 * compatibility with the WhatsApp bot — the source of truth for "which
 * PINs can this phone operate" is {@link TsUserAccount}.
 *
 * {@code isAdmin} is new for the web dashboard (see V2 migration) and has
 * no equivalent in the WhatsApp bot.
 */
@Entity
@Table(name = "ts_users")
@Getter
@Setter
@NoArgsConstructor
public class TsUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "phone_number", nullable = false, unique = true, length = 20)
    private String phoneNumber;

    @Column(name = "company_name", length = 150)
    private String companyName;

    @Column(name = "first_name", length = 100)
    private String firstName;

    @Column(name = "last_name", length = 100)
    private String lastName;

    @Column(name = "kra_pin", length = 20)
    private String kraPin;

    @Column(name = "taxpayer_type", length = 30)
    private String taxpayerType;

    @Column(name = "pin_status", length = 30)
    private String pinStatus;

    @Column(name = "email", length = 150)
    private String email;

    @Column(name = "status", nullable = false, length = 20)
    private String status = "active";

    @Column(name = "is_admin", nullable = false)
    private boolean admin = false;

    @Column(name = "created_on", nullable = false)
    private LocalDateTime createdOn;

    @Column(name = "modified_on", nullable = false)
    private LocalDateTime modifiedOn;

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdOn = now;
        this.modifiedOn = now;
    }

    @PreUpdate
    void onUpdate() {
        this.modifiedOn = LocalDateTime.now();
    }

    /** Same fallback logic as the PHP controller's _display_name(). */
    public String displayName() {
        String full = ((firstName == null ? "" : firstName) + " " + (lastName == null ? "" : lastName)).trim();
        if (!full.isEmpty()) return full;
        return companyName == null ? "" : companyName;
    }
}
