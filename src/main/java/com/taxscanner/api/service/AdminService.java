package com.taxscanner.api.service;

import com.taxscanner.api.dto.admin.AdminStatsResponse;
import com.taxscanner.api.dto.admin.MonthlyRegistrations;
import com.taxscanner.api.entity.TsAccount;
import com.taxscanner.api.entity.TsUserAccount;
import com.taxscanner.api.repository.AccountRepository;
import com.taxscanner.api.repository.ReceiptRepository;
import com.taxscanner.api.repository.UserAccountRepository;
import com.taxscanner.api.util.DateUtils;
import com.taxscanner.api.util.PhoneUtils;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class AdminService {

    private final AccountRepository accountRepository;
    private final UserAccountRepository userAccountRepository;
    private final ReceiptRepository receiptRepository;

    public AdminService(AccountRepository accountRepository, UserAccountRepository userAccountRepository, ReceiptRepository receiptRepository) {
        this.accountRepository = accountRepository;
        this.userAccountRepository = userAccountRepository;
        this.receiptRepository = receiptRepository;
    }

    @Transactional(readOnly = true)
    public AdminStatsResponse buildStats() {
        long pinsRegistered = accountRepository.count();
        long pinsRegisteredDelta = accountRepository.countByCreatedOnGreaterThanEqual(LocalDateTime.now().minusDays(30));
        long activeOwners = userAccountRepository.countDistinctUsersByRole(TsUserAccount.ROLE_OWNER);
        long accountManagers = userAccountRepository.countDistinctUsersByRole(TsUserAccount.ROLE_DELEGATE);
        long receiptsPlatformWide = receiptRepository.countByStatus("saved");

        List<String[]> recentPins = buildRecentPins();
        MonthlyRegistrations monthly = buildMonthlyRegistrations();

        return new AdminStatsResponse(pinsRegistered, pinsRegisteredDelta, activeOwners, accountManagers, receiptsPlatformWide, recentPins, monthly);
    }

    /** [kra_pin, type, maskedOwnerPhone, registeredDateDisplay] per account, newest first, capped at 5 — matches API contract section 5.1. */
    private List<String[]> buildRecentPins() {
        List<TsAccount> accounts = accountRepository.findAllByOrderByCreatedOnDesc(PageRequest.of(0, 5));
        List<String[]> rows = new ArrayList<>();

        for (TsAccount account : accounts) {
            List<TsUserAccount> owners = userAccountRepository.findOwnersByAccountId(account.getId());
            String ownerPhone = owners.isEmpty() ? "\u2014" : PhoneUtils.mask(owners.get(0).getUser().getPhoneNumber());
            rows.add(new String[]{
                account.getKraPin(),
                account.taxpayerCategory(),
                ownerPhone,
                DateUtils.display(account.getCreatedOn())
            });
        }
        return rows;
    }

    /** 6 months, oldest -> newest, counts of accounts created in each. */
    private MonthlyRegistrations buildMonthlyRegistrations() {
        YearMonth current = YearMonth.now();
        LocalDateTime since = current.minusMonths(5).atDay(1).atStartOfDay();

        Map<String, Integer> countsByYm = new HashMap<>();
        for (Object[] row : accountRepository.countMonthlyRegistrationsSince(since)) {
            countsByYm.put((String) row[0], ((Number) row[1]).intValue());
        }

        List<Integer> counts = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        for (int i = 5; i >= 0; i--) {
            YearMonth ym = current.minusMonths(i);
            String key = ym.toString(); // "yyyy-MM", matches the date_format('%Y-%m') in the repository query
            counts.add(countsByYm.getOrDefault(key, 0));
            labels.add(ym.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH));
        }
        return new MonthlyRegistrations(counts, labels);
    }
}
