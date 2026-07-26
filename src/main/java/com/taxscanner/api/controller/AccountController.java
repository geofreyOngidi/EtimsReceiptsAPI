package com.taxscanner.api.controller;

import com.taxscanner.api.dto.account.AddAccountRequest;
import com.taxscanner.api.dto.account.InviteRequest;
import com.taxscanner.api.dto.account.PinLookupResponse;
import com.taxscanner.api.dto.auth.AccountDto;
import com.taxscanner.api.security.UserPrincipal;
import com.taxscanner.api.service.AccountService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** See API contract section 3 for the full request/response shapes. */
@RestController

@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }


    @GetMapping
    public ResponseEntity<List<AccountDto>> listMyAccounts() {
        Integer userId = UserPrincipal.current().userId();
        return ResponseEntity.ok(accountService.listMyAccounts(userId));
    }

    @GetMapping("/lookup")
    public ResponseEntity<PinLookupResponse> lookup(@RequestParam String pin) {
        return ResponseEntity.ok(accountService.lookupPin(pin));
    }

    @PostMapping
    public ResponseEntity<AccountDto> addAccount(@Valid @RequestBody AddAccountRequest request) {
        Integer userId = UserPrincipal.current().userId();
        AccountDto account = accountService.addAccount(userId, request.pinOrId());
        return ResponseEntity.ok(account);
    }

    @PostMapping("/invites")
    public ResponseEntity<Void> invite(@Valid @RequestBody InviteRequest request) {
        Integer inviterId = UserPrincipal.current().userId();
        accountService.inviteAccountManager(
            inviterId, request.phone(), request.firstName(), request.lastName(), request.email(), request.accountIds()
        );
        return ResponseEntity.noContent().build();
    }
}
