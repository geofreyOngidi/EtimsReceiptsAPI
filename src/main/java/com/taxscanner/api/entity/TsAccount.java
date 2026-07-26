package com.taxscanner.api.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * ts_accounts — one row per verified KRA PIN ("what receipts are filed
 * under"), independent of who registered it. Unique on kra_pin.
 */
@Entity
@Table(name = "ts_accounts")
@Getter
@Setter
@NoArgsConstructor
public class TsAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "kra_pin", nullable = false, unique = true, length = 20)
    private String kraPin;

    @Column(name = "taxpayer_type", length = 30)
    private String taxpayerType;

    @Column(name = "pin_status", length = 30)
    private String pinStatus;

    @Column(name = "company_name", length = 150)
    private String companyName;

    @Column(name = "first_name", length = 100)
    private String firstName;

    @Column(name = "last_name", length = 100)
    private String lastName;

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

    /** Company name if this is a company PIN, else the taxpayer's full name — same rule as the PHP _account_name(). */
    public String displayName() {
        if (companyName != null && !companyName.isBlank()) return companyName;
        String full = ((firstName == null ? "" : firstName) + " " + (lastName == null ? "" : lastName)).trim();
        return full;
    }

    /** Same Individual/Company rule as the PHP controller: anything not explicitly "Individual" is treated as a company. */
    public String taxpayerCategory() {
        return "Individual".equalsIgnoreCase(taxpayerType) ? "Individual" : "Company";
    }
}
