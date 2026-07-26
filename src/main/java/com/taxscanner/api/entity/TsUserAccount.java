package com.taxscanner.api.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * ts_user_accounts — pivot: which phones can operate which accounts, and
 * whether they're the 'owner' (verified the PIN themselves) or a
 * 'delegate' (invited by an owner). Only owners may invite further
 * colleagues (enforced in the service layer, not here).
 *
 * The web app's API contract calls this role "manager" instead of
 * "delegate" — see {@code RoleMapper} for the translation. The DB column
 * stays "delegate" so it lines up with the PHP bot's vocabulary.
 */
@Entity
@Table(name = "ts_user_accounts", uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "account_id"}))
@Getter
@Setter
@NoArgsConstructor
public class TsUserAccount {

    public static final String ROLE_OWNER = "owner";
    public static final String ROLE_DELEGATE = "delegate";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private TsUser user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false)
    private TsAccount account;

    @Column(name = "role", nullable = false, length = 20)
    private String role = ROLE_OWNER;

    @Column(name = "created_on", nullable = false)
    private LocalDateTime createdOn;

    @PrePersist
    void onCreate() {
        this.createdOn = LocalDateTime.now();
    }

    public boolean isOwner() {
        return ROLE_OWNER.equals(role);
    }
}
