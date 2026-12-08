package com.example.workops.common.web;

import com.example.workops.common.security.CurrentUserProvider;
import com.example.workops.common.security.LoginUserContext;
import com.example.workops.common.security.PermissionSetCode;
import com.example.workops.common.security.PermissionSetContext;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** 共通layoutのヘッダーと左パネルに、権限で出し分けた項目を渡す。 */
@ControllerAdvice
public class NavigationModelAdvice {

  private static final Set<String> REQUEST_VIEW_PERMISSIONS =
      codes(
          PermissionSetCode.REQUEST_VIEWER,
          PermissionSetCode.REQUEST_EDITOR,
          PermissionSetCode.REQUEST_MANAGER);

  private static final Set<String> ASSET_VIEW_PERMISSIONS =
      codes(
          PermissionSetCode.ASSET_VIEWER,
          PermissionSetCode.ASSET_EDITOR,
          PermissionSetCode.ASSET_MANAGER);

  private static final Set<String> ASSET_EDIT_PERMISSIONS =
      codes(PermissionSetCode.ASSET_EDITOR, PermissionSetCode.ASSET_MANAGER);

  private static final Set<String> PURCHASE_PERMISSIONS =
      codes(PermissionSetCode.PURCHASE_STAFF, PermissionSetCode.PURCHASE_MANAGER);

  private final CurrentUserProvider currentUserProvider;
  private final NavigationCountProvider navigationCountProvider;
  private final PurchaseWebProperties purchaseWebProperties;

  public NavigationModelAdvice(
      CurrentUserProvider currentUserProvider,
      NavigationCountProvider navigationCountProvider,
      PurchaseWebProperties purchaseWebProperties) {
    this.currentUserProvider = currentUserProvider;
    this.navigationCountProvider = navigationCountProvider;
    this.purchaseWebProperties = purchaseWebProperties;
  }

  @ModelAttribute("nav")
  public Navigation navigation() {
    return currentUserProvider.currentUser().map(this::toNavigation).orElse(null);
  }

  Navigation toNavigation(LoginUserContext currentUser) {
    Set<String> held =
        currentUser.permissionSets().stream()
            .map(PermissionSetContext::code)
            .collect(Collectors.toSet());
    boolean platformAdmin = held.contains(PermissionSetCode.PLATFORM_ADMIN.name());
    boolean tenantManager = held.contains(PermissionSetCode.TENANT_MANAGER.name());
    boolean assetIntakes = held.stream().anyMatch(ASSET_EDIT_PERMISSIONS::contains);
    boolean purchase =
        purchaseWebProperties.hasWebUrl() && held.stream().anyMatch(PURCHASE_PERMISSIONS::contains);
    return new Navigation(
        currentUser.displayName(),
        held.stream().anyMatch(REQUEST_VIEW_PERMISSIONS::contains),
        held.contains(PermissionSetCode.REQUEST_MANAGER.name()),
        held.stream().anyMatch(ASSET_VIEW_PERMISSIONS::contains),
        assetIntakes,
        held.contains(PermissionSetCode.ASSET_MANAGER.name()),
        platformAdmin,
        tenantManager,
        platformAdmin,
        tenantManager,
        purchase ? purchaseWebProperties.webUrl() : null,
        assetIntakes ? navigationCountProvider.countPendingAssetIntakes() : 0);
  }

  private static Set<String> codes(PermissionSetCode... permissionSetCodes) {
    return Arrays.stream(permissionSetCodes)
        .map(PermissionSetCode::name)
        .collect(Collectors.toUnmodifiableSet());
  }
}
