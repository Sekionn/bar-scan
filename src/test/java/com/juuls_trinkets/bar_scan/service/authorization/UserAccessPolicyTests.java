package com.juuls_trinkets.bar_scan.service.authorization;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.juuls_trinkets.bar_scan.dto.AuthCapabilitiesDTO;

class UserAccessPolicyTests {

    private final UserAccessPolicy userAccessPolicy = new UserAccessPolicy();

    @Test
    void dataAnalystCanUseWebDataButCannotManageUsersOrShops() {
        AuthCapabilitiesDTO capabilities = userAccessPolicy.capabilities("ROLE_DATA_ANALYST");

        assertThat(capabilities.canUseWebData()).isTrue();
        assertThat(capabilities.canViewUsers()).isTrue();
        assertThat(capabilities.canManageUsers()).isFalse();
        assertThat(capabilities.canViewShops()).isTrue();
        assertThat(capabilities.canManageShops()).isFalse();
        assertThat(capabilities.canAssignShopAndRole()).isFalse();
        assertThat(capabilities.canAccessSuperUserPassword()).isFalse();
        assertThat(capabilities.canManagePlatform()).isFalse();
    }

    @Test
    void mobileUserCannotUseWebData() {
        AuthCapabilitiesDTO capabilities = userAccessPolicy.capabilities("ROLE_USER");

        assertThat(capabilities.canUseWebData()).isFalse();
    }

    @Test
    void onlyMobileUsersCanUseMobileScanning() {
        assertThat(userAccessPolicy.canUseMobileScanning("ROLE_USER")).isTrue();
        assertThat(userAccessPolicy.canUseMobileScanning("ROLE_ADMIN")).isFalse();
        assertThat(userAccessPolicy.canUseMobileScanning("ROLE_DATA_ANALYST")).isFalse();
    }

    @Test
    void onlySuperAdminsCanManageThePlatform() {
        assertThat(userAccessPolicy.capabilities("ROLE_SUPER_ADMIN").canManagePlatform()).isTrue();
        assertThat(userAccessPolicy.capabilities("ROLE_ADMIN").canManagePlatform()).isFalse();
    }
}
