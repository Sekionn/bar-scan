package com.juuls_trinkets.bar_scan.service.companyonboarding;

import java.util.Locale;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.juuls_trinkets.bar_scan.dto.CompanyResponseDTO;
import com.juuls_trinkets.bar_scan.dto.OnboardCompanyRequestDTO;
import com.juuls_trinkets.bar_scan.dto.OnboardCompanyResponseDTO;
import com.juuls_trinkets.bar_scan.dto.PendingSignupRequestDTO;
import com.juuls_trinkets.bar_scan.dto.PendingSignupRequestPageDTO;
import com.juuls_trinkets.bar_scan.dto.UserResponseDTO;
import com.juuls_trinkets.bar_scan.exception.BadRequestException;
import com.juuls_trinkets.bar_scan.exception.DuplicateResourceException;
import com.juuls_trinkets.bar_scan.exception.ResourceNotFoundException;
import com.juuls_trinkets.bar_scan.model.AppUser;
import com.juuls_trinkets.bar_scan.model.Company;
import com.juuls_trinkets.bar_scan.repository.CompanyRepository;
import com.juuls_trinkets.bar_scan.repository.UserRepository;
import com.juuls_trinkets.bar_scan.service.authorization.UserAccessPolicy;
import com.juuls_trinkets.bar_scan.service.passwordreset.PasswordResetApplicationService;

@Service
public class CompanyOnboardingService implements CompanyOnboardingApplicationService {

    private static final String PAYMENT_PAID = "PAID";
    private static final String ONBOARDING_COMPLETED = "COMPLETED";
    private static final String ONBOARDING_PENDING_APPROVAL = "PENDING_APPROVAL";
    private static final String CONTACT_APPROVED = "APPROVED";

    private final NamedParameterJdbcTemplate template;
    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserAccessPolicy userAccessPolicy;
    private final PasswordResetApplicationService passwordResetService;

    public CompanyOnboardingService(
            NamedParameterJdbcTemplate template,
            CompanyRepository companyRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            UserAccessPolicy userAccessPolicy,
            PasswordResetApplicationService passwordResetService
    ) {
        this.template = template;
        this.companyRepository = companyRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.userAccessPolicy = userAccessPolicy;
        this.passwordResetService = passwordResetService;
    }

    @Transactional
    @Override
    public OnboardCompanyResponseDTO onboardCompany(OnboardCompanyRequestDTO request) {
        String adminEmail = request.getAdminEmail().trim().toLowerCase(Locale.ROOT);

        userRepository.findByUsername(adminEmail).ifPresent(user -> {
            throw new DuplicateResourceException("Admin email already exists");
        });

        Company company = companyRepository.create(new Company(
                UUID.randomUUID(),
                request.getCompanyName().trim(),
                request.getAllowedUserCount(),
                request.getCompanyName().trim()
        ));

        AppUser admin = userRepository.create(new AppUser(
                UUID.randomUUID(),
                adminEmail,
                passwordEncoder.encode(request.getAdminPassword()),
                company.getId(),
                null,
                "ROLE_ADMIN"
        ));

        return new OnboardCompanyResponseDTO(
                new CompanyResponseDTO(company),
                new UserResponseDTO(admin, userAccessPolicy)
        );
    }

    @Transactional
    @Override
    public OnboardCompanyResponseDTO onboardPaidSignup(UUID signupId) {
        SignupRequestRow signup = findSignupForUpdate(signupId);

        if (ONBOARDING_COMPLETED.equals(signup.onboardingStatus())) {
            Company company = companyRepository.findById(signup.onboardedCompanyId())
                    .orElseThrow(() -> new ResourceNotFoundException("Onboarded company not found"));
            AppUser admin = userRepository.findById(signup.onboardedAdminUserId())
                    .orElseThrow(() -> new ResourceNotFoundException("Onboarded admin user not found"));
            return new OnboardCompanyResponseDTO(new CompanyResponseDTO(company), new UserResponseDTO(admin, userAccessPolicy));
        }

        if (!PAYMENT_PAID.equals(signup.paymentStatus())) {
            throw new BadRequestException("Signup payment has not been completed");
        }

        userRepository.findByUsername(signup.adminEmail()).ifPresent(user -> {
            throw new DuplicateResourceException("Admin email already exists");
        });

        Company company = companyRepository.create(new Company(
                UUID.randomUUID(),
                signup.companyName(),
                signup.allowedUserCount(),
                signup.companyName()
        ));

        AppUser admin = userRepository.create(new AppUser(
                UUID.randomUUID(),
                signup.adminEmail(),
                signup.adminPasswordHash(),
                company.getId(),
                null,
                "ROLE_ADMIN"
        ));

        template.update(
                """
                update signup_requests
                set onboarding_status = :onboardingStatus,
                    onboarded_company_id = :companyId,
                    onboarded_admin_user_id = :adminUserId
                where id = :id
                """,
                Map.of(
                        "id", signup.id().toString(),
                        "onboardingStatus", ONBOARDING_COMPLETED,
                        "companyId", company.getId().toString(),
                        "adminUserId", admin.getId().toString()
                )
        );

        return new OnboardCompanyResponseDTO(
                new CompanyResponseDTO(company),
                new UserResponseDTO(admin, userAccessPolicy)
        );
    }

    @Transactional
    @Override
    public OnboardCompanyResponseDTO approveContactSignup(UUID signupId) {
        SignupRequestRow signup = findSignupForUpdate(signupId);

        if (ONBOARDING_COMPLETED.equals(signup.onboardingStatus())) {
            Company company = companyRepository.findById(signup.onboardedCompanyId())
                    .orElseThrow(() -> new ResourceNotFoundException("Onboarded company not found"));
            AppUser admin = userRepository.findById(signup.onboardedAdminUserId())
                    .orElseThrow(() -> new ResourceNotFoundException("Onboarded admin user not found"));
            passwordResetService.issuePasswordSetupEmail(admin);
            return new OnboardCompanyResponseDTO(new CompanyResponseDTO(company), new UserResponseDTO(admin, userAccessPolicy));
        }

        if (!ONBOARDING_PENDING_APPROVAL.equals(signup.onboardingStatus())) {
            throw new BadRequestException("Signup request is not awaiting approval");
        }

        userRepository.findByUsername(signup.adminEmail()).ifPresent(user -> {
            throw new DuplicateResourceException("Admin email already exists");
        });

        Company company = companyRepository.create(new Company(
                UUID.randomUUID(),
                signup.companyName(),
                signup.allowedUserCount(),
                signup.companyName()
        ));

        AppUser admin = userRepository.create(new AppUser(
                UUID.randomUUID(),
                signup.adminEmail(),
                signup.adminPasswordHash(),
                company.getId(),
                null,
                "ROLE_ADMIN"
        ));

        template.update(
                """
                update signup_requests
                set contact_status = :contactStatus,
                    onboarding_status = :onboardingStatus,
                    onboarded_company_id = :companyId,
                    onboarded_admin_user_id = :adminUserId
                where id = :id
                """,
                Map.of(
                        "id", signup.id().toString(),
                        "contactStatus", CONTACT_APPROVED,
                        "onboardingStatus", ONBOARDING_COMPLETED,
                        "companyId", company.getId().toString(),
                        "adminUserId", admin.getId().toString()
                )
        );

        passwordResetService.issuePasswordSetupEmail(admin);

        return new OnboardCompanyResponseDTO(
                new CompanyResponseDTO(company),
                new UserResponseDTO(admin, userAccessPolicy)
        );
    }

    @Override
    public PendingSignupRequestPageDTO findPendingContactSignups(int page, int size) {
        Long total = template.queryForObject(
                """
                select count(*)
                from signup_requests
                where onboarding_status = :onboardingStatus
                """,
                Map.of("onboardingStatus", ONBOARDING_PENDING_APPROVAL),
                Long.class
        );
        long totalElements = total == null ? 0 : total;
        int totalPages = totalElements == 0 ? 0 : (int) Math.ceil((double) totalElements / size);
        int currentPage = totalPages == 0 ? 0 : Math.min(page, totalPages - 1);

        List<PendingSignupRequestDTO> requests = template.query(
                """
                select id, company_name, allowed_user_count, admin_email, message, created_at
                from signup_requests
                where onboarding_status = :onboardingStatus
                order by created_at asc
                limit :limit offset :offset
                """,
                Map.of(
                        "onboardingStatus", ONBOARDING_PENDING_APPROVAL,
                        "limit", size,
                        "offset", (long) currentPage * size
                ),
                (result, rowNumber) -> new PendingSignupRequestDTO(
                        UUID.fromString(result.getString("id")),
                        result.getString("company_name"),
                        result.getInt("allowed_user_count"),
                        result.getString("admin_email"),
                        result.getString("message"),
                        result.getTimestamp("created_at").toInstant()
                )
        );
        return new PendingSignupRequestPageDTO(requests, currentPage, size, totalElements, totalPages);
    }

    private SignupRequestRow findSignupForUpdate(UUID signupId) {
        List<SignupRequestRow> rows = template.query(
                "select * from signup_requests where id = :id for update",
                Map.of("id", signupId.toString()),
                (result, rowNumber) -> new SignupRequestRow(
                        UUID.fromString(result.getString("id")),
                        result.getString("company_name"),
                        result.getInt("allowed_user_count"),
                        result.getString("admin_email"),
                        result.getString("admin_password_hash"),
                        result.getString("payment_status"),
                        result.getString("onboarding_status"),
                        result.getString("contact_status"),
                        nullableUuid(result.getString("onboarded_company_id")),
                        nullableUuid(result.getString("onboarded_admin_user_id"))
                )
        );
        return rows.stream()
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Signup request not found"));
    }

    private static UUID nullableUuid(String value) {
        return value == null ? null : UUID.fromString(value);
    }
}
