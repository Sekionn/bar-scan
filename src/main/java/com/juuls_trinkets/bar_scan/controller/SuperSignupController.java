package com.juuls_trinkets.bar_scan.controller;

import java.util.UUID;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.juuls_trinkets.bar_scan.dto.OnboardCompanyResponseDTO;
import com.juuls_trinkets.bar_scan.dto.PendingSignupRequestPageDTO;
import com.juuls_trinkets.bar_scan.service.companyonboarding.CompanyOnboardingApplicationService;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@RestController
@RequestMapping("/super/signup-requests")
@Validated
public class SuperSignupController {

    private final CompanyOnboardingApplicationService companyOnboardingService;

    public SuperSignupController(CompanyOnboardingApplicationService companyOnboardingService) {
        this.companyOnboardingService = companyOnboardingService;
    }

    @GetMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public PendingSignupRequestPageDTO pendingRequests(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "25") @Min(1) @Max(100) int size
    ) {
        return companyOnboardingService.findPendingContactSignups(page, size);
    }

    @PostMapping("/{signupId}/approve")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public OnboardCompanyResponseDTO approve(@PathVariable UUID signupId) {
        return companyOnboardingService.approveContactSignup(signupId);
    }
}
