package com.juuls_trinkets.bar_scan.controller;

import java.util.UUID;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.juuls_trinkets.bar_scan.dto.OnboardCompanyResponseDTO;
import com.juuls_trinkets.bar_scan.service.companyonboarding.CompanyOnboardingApplicationService;

@RestController
@RequestMapping("/super/signup-requests")
public class SuperSignupController {

    private final CompanyOnboardingApplicationService companyOnboardingService;

    public SuperSignupController(CompanyOnboardingApplicationService companyOnboardingService) {
        this.companyOnboardingService = companyOnboardingService;
    }

    @PostMapping("/{signupId}/approve")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public OnboardCompanyResponseDTO approve(@PathVariable UUID signupId) {
        return companyOnboardingService.approveContactSignup(signupId);
    }
}
