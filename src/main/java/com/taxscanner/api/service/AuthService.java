package com.taxscanner.api.service;

import com.taxscanner.api.dto.auth.AccountDto;
import com.taxscanner.api.dto.auth.AuthResponse;
import com.taxscanner.api.dto.auth.UserDto;
import com.taxscanner.api.entity.TsUser;
import com.taxscanner.api.entity.TsUserAccount;
import com.taxscanner.api.exception.NotFoundException;
import com.taxscanner.api.repository.UserAccountRepository;
import com.taxscanner.api.repository.UserRepository;
import com.taxscanner.api.security.JwtService;
import com.taxscanner.api.util.RoleMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final UserAccountRepository userAccountRepository;
    private final OtpService otpService;
    private final JwtService jwtService;

    public AuthService(
        UserRepository userRepository,
        UserAccountRepository userAccountRepository,
        OtpService otpService,
        JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.userAccountRepository = userAccountRepository;
        this.otpService = otpService;
        this.jwtService = jwtService;
    }

    public void sendOtp(String phone) {
        otpService.sendOtp(phone);
    }

    @Transactional
    public AuthResponse verifyOtpAndLogin(String phone, String code) {
        otpService.verifyOtp(phone, code);

        TsUser user = userRepository.findByPhoneNumber(phone)
            .orElseThrow(() -> new NotFoundException("PHONE_NOT_REGISTERED", "No account found for that number."));

        String token = jwtService.generateToken(user);
        UserDto userDto = toUserDto(user);
        return new AuthResponse(token, userDto);
    }

    public UserDto toUserDto(TsUser user) {
        List<TsUserAccount> links = userAccountRepository.findAllByUserIdOrderByRoleAndAccountName(user.getId());
        List<AccountDto> accounts = links.stream()
            .map(link -> new AccountDto(
                link.getAccount().getId(),
                link.getAccount().getKraPin(),
                link.getAccount().displayName(),
                RoleMapper.toApiRole(link.getRole())
            ))
            .toList();

        String role = resolveTopLevelRole(user, links);
        return new UserDto(user.displayName(), user.getPhoneNumber(), role, accounts);
    }

    /**
     * See API contract §2.2: "admin" for platform admins, else "owner" if
     * they own >=1 account, else "manager". This is deliberately NOT the
     * same thing as "role on their first account" — a user can own some
     * accounts and be a delegate on others.
     */
    private String resolveTopLevelRole(TsUser user, List<TsUserAccount> links) {
        if (user.isAdmin()) return "admin";
        boolean ownsAny = links.stream().anyMatch(TsUserAccount::isOwner);
        return ownsAny ? "owner" : "manager";
    }
}
