package com.taxscanner.api.controller;

import com.taxscanner.api.dto.admin.AdminStatsResponse;
import com.taxscanner.api.service.AdminService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * See API contract section 5. @PreAuthorize is the server-side
 * enforcement of "admin-role only" — the frontend also hides this tab
 * client-side via RequireAdmin, but that's cosmetic, not security; this
 * annotation is what actually stops a non-admin JWT from reading it.
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/stats")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AdminStatsResponse> stats() {
        return ResponseEntity.ok(adminService.buildStats());
    }
}
