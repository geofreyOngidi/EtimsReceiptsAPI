package com.taxscanner.api.service;

import com.taxscanner.api.dto.account.PinLookupResponse;
import com.taxscanner.api.entity.TsAccount;
import com.taxscanner.api.entity.TsUser;
import com.taxscanner.api.entity.TsUserAccount;
import com.taxscanner.api.exception.ForbiddenException;
import com.taxscanner.api.exception.NotFoundException;
import com.taxscanner.api.exception.UnprocessableEntityException;
import com.taxscanner.api.repository.AccountRepository;
import com.taxscanner.api.repository.UserAccountRepository;
import com.taxscanner.api.repository.UserRepository;
import com.taxscanner.api.util.DateUtils;
import com.taxscanner.api.util.PhoneUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final UserRepository userRepository;
    private final UserAccountRepository userAccountRepository;
    private final KraVerificationService kraVerificationService;
    private final WhatsAppNotificationService notificationService;

    public AccountService(
        AccountRepository accountRepository,
        UserRepository userRepository,
        UserAccountRepository userAccountRepository,
        KraVerificationService kraVerificationService,
        WhatsAppNotificationService notificationService
    ) {
        this.accountRepository = accountRepository;
        this.userRepository = userRepository;
        this.userAccountRepository = userAccountRepository;
        this.kraVerificationService = kraVerificationService;
        this.notificationService = notificationService;
    }

    // ============================================================
    // GET /api/accounts/lookup — see API contract §3.2
    // ============================================================

    @Transactional(readOnly = true)
    public PinLookupResponse lookupPin(String rawPin) {
        String pin = rawPin == null ? "" : rawPin.trim().toUpperCase();
        TsAccount account = accountRepository.findByKraPin(pin)
            .orElseThrow(() -> new NotFoundException("PIN_NOT_FOUND", "No account found for that PIN."));

        List<TsUserAccount> owners = userAccountRepository.findOwnersByAccountId(account.getId());
        List<TsUserAccount> delegates = userAccountRepository.findDelegatesByAccountId(account.getId());

        String ownerDisplay = owners.isEmpty()
            ? "Unassigned"
            : formatPerson(owners.get(0).getUser());

        List<String> managerLines = delegates.stream()
            .map(link -> formatPerson(link.getUser()) + " \u2014 delegated " + DateUtils.display(link.getCreatedOn()))
            .toList();

        return new PinLookupResponse(
            account.displayName(),
            account.taxpayerCategory(),
            "Active", // ts_accounts.pin_status already tracks this; surfaced as a fixed label here for simplicity — swap in account.getPinStatus() if you want KRA's literal status text instead
            ownerDisplay,
            managerLines
        );
    }

    private String formatPerson(TsUser user) {
        String name = user.displayName();
        if (name.isBlank()) name = user.getPhoneNumber();
        return name + " (" + PhoneUtils.mask(user.getPhoneNumber()) + ")";
    }

    // ============================================================
    // GET /api/accounts — see API contract §3.1
    // ============================================================

    @Transactional(readOnly = true)
    public List<com.taxscanner.api.dto.auth.AccountDto> listMyAccounts(Integer userId) {
        return userAccountRepository.findAllByUserIdOrderByRoleAndAccountName(userId).stream()
            .map(link -> new com.taxscanner.api.dto.auth.AccountDto(
                link.getAccount().getId(),
                link.getAccount().getKraPin(),
                link.getAccount().displayName(),
                com.taxscanner.api.util.RoleMapper.toApiRole(link.getRole())
            ))
            .toList();
    }

    // ============================================================
    // POST /api/accounts — verify + add a PIN, always as owner. See §3.3
    // ============================================================

    @Transactional
    public com.taxscanner.api.dto.auth.AccountDto addAccount(Integer userId, String pinOrId) {
        KraLookupResult lookup = kraVerificationService.lookup(pinOrId);
        if (!lookup.success()) {
            throw new UnprocessableEntityException("KRA_VERIFICATION_FAILED", lookup.errorMessage());
        }

        TsAccount account = accountRepository.findByKraPin(lookup.kraPin()).orElseGet(TsAccount::new);
        account.setKraPin(lookup.kraPin());
        account.setTaxpayerType(lookup.taxpayerType());
        account.setPinStatus(lookup.pinStatus());
        account.setCompanyName(lookup.companyName());
        account.setFirstName(lookup.firstName());
        account.setLastName(lookup.lastName());
        account = accountRepository.save(account);

        linkUserToAccount(userId, account.getId(), TsUserAccount.ROLE_OWNER);

        return new com.taxscanner.api.dto.auth.AccountDto(account.getId(), account.getKraPin(), account.displayName(), "owner");
    }

    /** Idempotent link — mirrors Taxscanner_m::link_user_account(): upgrades delegate -> owner if needed, otherwise leaves an existing link alone. */
    @Transactional
    public void linkUserToAccount(Integer userId, Integer accountId, String role) {
        var existing = userAccountRepository.findByUserIdAndAccountId(userId, accountId);
        if (existing.isPresent()) {
            TsUserAccount link = existing.get();
            if (TsUserAccount.ROLE_OWNER.equals(role) && !link.isOwner()) {
                link.setRole(TsUserAccount.ROLE_OWNER);
                userAccountRepository.save(link);
            }
            return;
        }

        TsUserAccount link = new TsUserAccount();
        link.setUser(userRepository.findById(userId).orElseThrow());
        link.setAccount(accountRepository.findById(accountId).orElseThrow());
        link.setRole(role);
        userAccountRepository.save(link);
    }

    // ============================================================
    // POST /api/accounts/invites — see API contract §3.4
    // ============================================================

    @Transactional
    public void inviteAccountManager(Integer inviterId, String colleaguePhone, String firstName, String lastName, String email, List<String> kraPins) {
        if (!PhoneUtils.isValidKenyanWhatsapp(colleaguePhone)) {
            throw new com.taxscanner.api.exception.BadRequestException("INVALID_PHONE", "Enter a valid WhatsApp number in international format, e.g. 254712345678.");
        }

        // Resolve every PIN up front and check ownership BEFORE creating
        // anything — mirrors the WhatsApp bot's rule exactly: a delegate
        // can never be invited onto an account the inviter doesn't own,
        // even if the inviter is themselves a delegate on it.
        List<TsAccount> accounts = kraPins.stream()
            .map(pin -> accountRepository.findByKraPin(pin.trim().toUpperCase())
                .orElseThrow(() -> new NotFoundException("PIN_NOT_FOUND", "No account found for PIN " + pin + ".")))
            .toList();

        for (TsAccount account : accounts) {
            boolean ownsIt = userAccountRepository.existsByUserIdAndAccountIdAndRole(inviterId, account.getId(), TsUserAccount.ROLE_OWNER);
            if (!ownsIt) {
                throw new ForbiddenException("NOT_OWNER", "You can only invite a colleague onto accounts you own (" + account.getKraPin() + ").");
            }
        }

        TsUser colleague = userRepository.findByPhoneNumber(colleaguePhone).orElseGet(() -> {
            TsUser newUser = new TsUser();
            newUser.setPhoneNumber(colleaguePhone);
            newUser.setFirstName(firstName);
            newUser.setLastName(lastName);
            newUser.setEmail(email);
            newUser.setStatus("active");
            return userRepository.save(newUser);
        });

        StringBuilder accountLines = new StringBuilder();
        for (TsAccount account : accounts) {
            linkUserToAccount(colleague.getId(), account.getId(), TsUserAccount.ROLE_DELEGATE);
            accountLines.append("- ").append(account.getKraPin()).append(" - ").append(account.displayName()).append("\n");
        }

        TsUser inviter = userRepository.findById(inviterId).orElseThrow();
        String greetName = colleague.getFirstName() != null ? colleague.getFirstName() : "there";
        notificationService.send(colleaguePhone,
            "\uD83D\uDC4B Hi " + greetName + ", " + inviter.displayName() +
            " has added you on Tax Scanner to help manage receipts for:\n" + accountLines +
            "\nJust say \"Hi\" to get started \u2014 no registration needed.");
    }

    // ============================================================
    // Access-control helpers used by ReceiptController
    // ============================================================

    @Transactional(readOnly = true)
    public TsAccount requireAccountAccess(Integer userId, String kraPin) {
        TsAccount account = accountRepository.findByKraPin(kraPin.trim().toUpperCase())
            .orElseThrow(() -> new NotFoundException("PIN_NOT_FOUND", "No account found for that PIN."));

        boolean hasAccess = userAccountRepository.existsByUserIdAndAccountId(userId, account.getId());
        if (!hasAccess) {
            throw new ForbiddenException("NO_ACCOUNT_ACCESS", "You don't have access to this account.");
        }
        return account;
    }

    /** Same check as {@link #requireAccountAccess(Integer, String)} but starting from an account id — used when authorizing a single receipt download. */
    @Transactional(readOnly = true)
    public void requireAccountAccessById(Integer userId, Integer accountId) {
        if (accountId == null || !userAccountRepository.existsByUserIdAndAccountId(userId, accountId)) {
            throw new ForbiddenException("NO_ACCOUNT_ACCESS", "You don't have access to this receipt.");
        }
    }

    public long countAccountsCreatedSince(LocalDateTime since) {
        return accountRepository.countByCreatedOnGreaterThanEqual(since);
    }
}
