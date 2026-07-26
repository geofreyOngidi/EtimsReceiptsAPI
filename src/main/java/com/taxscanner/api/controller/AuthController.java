package com.taxscanner.api.controller;

import com.taxscanner.api.dto.auth.AuthResponse;
import com.taxscanner.api.dto.auth.OtpSendRequest;
import com.taxscanner.api.dto.auth.OtpVerifyRequest;
import com.taxscanner.api.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** See API contract section 2 for the full request/response shapes. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/otp/send")
    public ResponseEntity<Void> sendOtp(@Valid @RequestBody OtpSendRequest request) {
        authService.sendOtp(request.phone());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/otp/verify")
    public ResponseEntity<AuthResponse> verifyOtp(@Valid @RequestBody OtpVerifyRequest request) {
        AuthResponse response = authService.verifyOtpAndLogin(request.phone(), request.code());
        return ResponseEntity.ok(response);
    }

    /**
     * Stateless JWT means there's no server-side session to destroy — the
     * frontend clears its stored token and redirects regardless of this
     * call's outcome (see the client's logout() in api/client.js). This
     * exists mainly so that contract still holds if you ever move to a
     * token-blacklist or cookie-session model later.
     */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout() {
        return ResponseEntity.noContent().build();
    }
}
