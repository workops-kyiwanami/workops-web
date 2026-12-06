package com.example.workops.common.web;

import com.example.workops.common.security.CurrentUserProvider;
import com.example.workops.common.security.LoginUserContext;
import com.example.workops.common.security.PermissionSetCode;
import java.util.Set;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** MVP画面実装の起点になるトップ画面を表示するController。 */
@Controller
public class HomeController {


  /**
   * Top page lead text is supplied by the controller so daily web copy changes exercise backend
   * rendering.
   */
  private static final String HOME_LEAD_TEXT = "申請管理と資産管理の日常業務を一つの画面から始められます。";

  private static final Set<String> REQUEST_VIEW_PERMISSIONS =
      Set.of(
          PermissionSetCode.REQUEST_VIEWER.name(),
          PermissionSetCode.REQUEST_EDITOR.name(),
          PermissionSetCode.REQUEST_MANAGER.name());

  private static final Set<String> ASSET_VIEW_PERMISSIONS =
      Set.of(
          PermissionSetCode.ASSET_VIEWER.name(),
          PermissionSetCode.ASSET_EDITOR.name(),
          PermissionSetCode.ASSET_MANAGER.name());

  private final CurrentUserProvider currentUserProvider;

  public HomeController(CurrentUserProvider currentUserProvider) {
    this.currentUserProvider = currentUserProvider;
  }

  @GetMapping("/")
  public String index(Model model) {
    LoginUserContext currentUser = currentUserProvider.requireCurrentUser();
    boolean canManageTenant = hasPermission(currentUser, PermissionSetCode.TENANT_MANAGER);
    boolean canManagePlatform = hasPermission(currentUser, PermissionSetCode.PLATFORM_ADMIN);

    // Top-page links mirror each target controller's @PreAuthorize expression.
    model.addAttribute("homeLeadText", HOME_LEAD_TEXT);
    model.addAttribute(
        "canViewRequests", hasAnyPermission(currentUser, REQUEST_VIEW_PERMISSIONS));
    model.addAttribute("canViewAssets", hasAnyPermission(currentUser, ASSET_VIEW_PERMISSIONS));
    model.addAttribute(
        "canManageRequestTypes", hasPermission(currentUser, PermissionSetCode.REQUEST_MANAGER));
    model.addAttribute(
        "canManageAssetCategories", hasPermission(currentUser, PermissionSetCode.ASSET_MANAGER));
    model.addAttribute("canManagePlatformCompanies", canManagePlatform);
    model.addAttribute("canManagePlatformDepartments", canManagePlatform);
    model.addAttribute("canManageTenantDepartments", canManageTenant);
    model.addAttribute("canManagePlatformUsers", canManagePlatform);
    model.addAttribute("canManageTenantUsers", canManageTenant);
    return "index";
  }

  private boolean hasPermission(LoginUserContext currentUser, PermissionSetCode permissionCode) {
    return currentUser.permissionSets().stream()
        .anyMatch(permissionSet -> permissionSet.code().equals(permissionCode.name()));
  }

  private boolean hasAnyPermission(LoginUserContext currentUser, Set<String> permissionCodes) {
    return currentUser.permissionSets().stream()
        .anyMatch(permissionSet -> permissionCodes.contains(permissionSet.code()));
  }
}
