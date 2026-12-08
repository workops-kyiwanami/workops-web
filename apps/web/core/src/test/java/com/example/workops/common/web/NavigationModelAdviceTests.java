package com.example.workops.common.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.workops.common.security.CurrentUserProvider;
import com.example.workops.common.security.LoginUserContext;
import com.example.workops.common.security.PermissionSetContext;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class NavigationModelAdviceTests {

  private static final String PURCHASE_URL = "https://purchase.example.com";

  private final CurrentUserProvider currentUserProvider = mock(CurrentUserProvider.class);
  private final NavigationCountProvider navigationCountProvider =
      mock(NavigationCountProvider.class);

  @Test
  void platformAdminSeesCompaniesAndAllUsersOnly() {
    Navigation nav = navigation(PURCHASE_URL, "PLATFORM_ADMIN");

    assertThat(nav.companies()).isTrue();
    assertThat(nav.platformUsers()).isTrue();
    assertThat(nav.usersPath()).isEqualTo("/admin/users");
    assertThat(nav.adminPath()).isEqualTo("/admin/companies");
    assertThat(nav.departments()).isFalse();
    assertThat(nav.tenantUsers()).isFalse();
    assertThat(nav.requests()).isFalse();
    assertThat(nav.assets()).isFalse();
    assertThat(nav.purchaseApp()).isFalse();
  }

  @Test
  void tenantManagerSeesBusinessAndTenantManagement() {
    Navigation nav = navigation(PURCHASE_URL, "TENANT_MANAGER", "REQUEST_MANAGER", "ASSET_MANAGER");

    assertThat(nav.requests()).isTrue();
    assertThat(nav.requestTypes()).isTrue();
    assertThat(nav.assets()).isTrue();
    assertThat(nav.assetIntakes()).isTrue();
    assertThat(nav.assetCategories()).isTrue();
    assertThat(nav.departments()).isTrue();
    assertThat(nav.tenantUsers()).isTrue();
    assertThat(nav.usersPath()).isEqualTo("/users");
    assertThat(nav.adminPath()).isEqualTo("/users");
    assertThat(nav.companies()).isFalse();
    assertThat(nav.platformUsers()).isFalse();
  }

  @Test
  void viewerSeesOnlyBusinessLists() {
    Navigation nav = navigation(PURCHASE_URL, "REQUEST_VIEWER", "ASSET_VIEWER");

    assertThat(nav.requests()).isTrue();
    assertThat(nav.assets()).isTrue();
    assertThat(nav.requestTypes()).isFalse();
    assertThat(nav.assetIntakes()).isFalse();
    assertThat(nav.assetCategories()).isFalse();
    assertThat(nav.adminApp()).isFalse();
    assertThat(nav.pendingAssetIntakeCount()).isZero();
    verify(navigationCountProvider, never()).countPendingAssetIntakes();
  }

  @Test
  void assetEditorSeesIntakesWithPendingCount() {
    when(navigationCountProvider.countPendingAssetIntakes()).thenReturn(3L);

    Navigation nav = navigation(PURCHASE_URL, "ASSET_EDITOR");

    assertThat(nav.assetIntakes()).isTrue();
    assertThat(nav.pendingAssetIntakeCount()).isEqualTo(3L);
    assertThat(nav.assetCategories()).isFalse();
  }

  @Test
  void purchaseStaffSeesPurchaseWhenUrlIsConfigured() {
    Navigation nav = navigation(PURCHASE_URL, "PURCHASE_STAFF");

    assertThat(nav.purchaseApp()).isTrue();
    assertThat(nav.purchaseUrl()).isEqualTo(PURCHASE_URL);
  }

  @Test
  void purchaseIsHiddenWhenUrlIsNotConfigured() {
    Navigation nav = navigation("", "PURCHASE_MANAGER");

    assertThat(nav.purchaseApp()).isFalse();
  }

  @Test
  void signedOutRequestHasNoNavigation() {
    when(currentUserProvider.currentUser()).thenReturn(Optional.empty());
    NavigationModelAdvice advice =
        new NavigationModelAdvice(
            currentUserProvider, navigationCountProvider, new PurchaseWebProperties(PURCHASE_URL));

    assertThat(advice.navigation()).isNull();
  }

  private Navigation navigation(String purchaseUrl, String... permissionCodes) {
    when(currentUserProvider.currentUser()).thenReturn(Optional.of(user(permissionCodes)));
    NavigationModelAdvice advice =
        new NavigationModelAdvice(
            currentUserProvider, navigationCountProvider, new PurchaseWebProperties(purchaseUrl));
    return advice.navigation();
  }

  private LoginUserContext user(String... permissionCodes) {
    boolean platform = List.of(permissionCodes).contains("PLATFORM_ADMIN");
    return new LoginUserContext(
        10L,
        "user",
        "利用者",
        "user@example.com",
        platform ? "PLATFORM" : "TENANT",
        platform ? null : 1L,
        Arrays.stream(permissionCodes).map(code -> new PermissionSetContext(code, code)).toList());
  }
}
