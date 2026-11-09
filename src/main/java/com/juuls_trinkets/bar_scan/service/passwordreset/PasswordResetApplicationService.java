package com.juuls_trinkets.bar_scan.service.passwordreset;

import com.juuls_trinkets.bar_scan.model.AppUser;

public interface PasswordResetApplicationService {

    void requestCompanyAdminPasswordReset(String email);

    void completePasswordReset(String token, String password);

    void issuePasswordSetupEmail(AppUser user);
}
