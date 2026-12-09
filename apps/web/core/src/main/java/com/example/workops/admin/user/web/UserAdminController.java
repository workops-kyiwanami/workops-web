package com.example.workops.admin.user.web;

import com.example.workops.admin.user.form.UserEditForm;
import com.example.workops.admin.user.form.UserForm;
import com.example.workops.admin.user.model.CompanySelectOption;
import com.example.workops.admin.user.model.UserDetail;
import com.example.workops.admin.user.model.UserEditTarget;
import com.example.workops.admin.user.model.UserListItem;
import com.example.workops.admin.user.service.UserAdminService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** ユーザー一覧・詳細画面を表示するController。 */
@Controller
public class UserAdminController {

  private final UserAdminService userAdminService;

  public UserAdminController(UserAdminService userAdminService) {
    this.userAdminService = userAdminService;
  }

  /** 会社に属さない運営のユーザーの一覧。会社のユーザーは会社詳細から開く。 */
  @GetMapping("/admin/users")
  @PreAuthorize("hasAuthority('PLATFORM_ADMIN')")
  public String platformList(Model model) {
    List<UserListItem> users = userAdminService.findOperatorUsers();
    prepareListModel(model, users, "operator");
    model.addAttribute("newHref", "/admin/users/new");
    return "admin/user/user-list";
  }

  /** WorkOps管理者が会社詳細から開く、その会社のユーザー一覧。 */
  @GetMapping("/admin/companies/{companyId}/users")
  @PreAuthorize("hasAuthority('PLATFORM_ADMIN')")
  public String companyList(@PathVariable Long companyId, Model model) {
    CompanySelectOption company = userAdminService.findActiveCompany(companyId);
    List<UserListItem> users = userAdminService.findCompanyUsers(companyId);
    prepareListModel(model, users, "company");
    model.addAttribute("company", company);
    model.addAttribute("newHref", "/admin/companies/" + companyId + "/users/new");
    return "admin/user/user-list";
  }

  @GetMapping("/admin/companies/{companyId}/users/new")
  @PreAuthorize("hasAuthority('PLATFORM_ADMIN')")
  public String companyNewForm(@PathVariable Long companyId, Model model) {
    model.addAttribute("userForm", UserForm.forCompany(companyId));
    prepareCompanyFormModel(model, userAdminService.findActiveCompany(companyId));
    return "admin/user/user-form";
  }

  @GetMapping("/admin/users/new")
  @PreAuthorize("hasAuthority('PLATFORM_ADMIN')")
  public String platformNewForm(Model model) {
    model.addAttribute("userForm", UserForm.forOperator());
    prepareOperatorFormModel(model);
    return "admin/user/user-form";
  }

  @PostMapping("/admin/users")
  @PreAuthorize("hasAuthority('PLATFORM_ADMIN')")
  public String platformCreate(
      @Valid @ModelAttribute("userForm") UserForm userForm,
      BindingResult bindingResult,
      Model model,
      RedirectAttributes redirectAttributes) {
    if (bindingResult.hasErrors()) {
      preparePlatformFormModel(model, userForm);
      return "admin/user/user-form";
    }

    Long userId;
    try {
      userId = userAdminService.createPlatformUser(userForm);
    } catch (ResponseStatusException exception) {
      if (exception.getStatusCode().value() == HttpStatus.BAD_REQUEST.value()) {
        rejectCreateError(bindingResult, exception);
        preparePlatformFormModel(model, userForm);
        return "admin/user/user-form";
      }
      throw exception;
    }

    redirectAttributes.addFlashAttribute("message", "ユーザーを登録しました。");
    return "redirect:/admin/users/" + userId;
  }

  @GetMapping("/admin/users/{userId}")
  @PreAuthorize("hasAuthority('PLATFORM_ADMIN')")
  public String platformDetail(@PathVariable Long userId, Model model) {
    UserDetail user = userAdminService.findPlatformUserDetail(userId);
    prepareDetailModel(
        model, user, true, userAdminService.findPlatformUserEditForm(userId).permissionSetCodes());
    return "admin/user/user-detail";
  }

  @GetMapping("/admin/users/{userId}/edit")
  @PreAuthorize("hasAuthority('PLATFORM_ADMIN')")
  public String platformEditForm(@PathVariable Long userId, Model model) {
    UserEditTarget user = userAdminService.findPlatformUserEditTarget(userId);
    model.addAttribute("userEditForm", userAdminService.findPlatformUserEditForm(userId));
    preparePlatformEditModel(model, user);
    return "admin/user/user-edit";
  }

  @PostMapping("/admin/users/{userId}/edit")
  @PreAuthorize("hasAuthority('PLATFORM_ADMIN')")
  public String platformUpdate(
      @PathVariable Long userId,
      @Valid @ModelAttribute("userEditForm") UserEditForm userEditForm,
      BindingResult bindingResult,
      Model model,
      RedirectAttributes redirectAttributes) {
    UserEditTarget user = userAdminService.findPlatformUserEditTarget(userId);
    if (bindingResult.hasErrors()) {
      preparePlatformEditModel(model, user);
      return "admin/user/user-edit";
    }

    try {
      userAdminService.updatePlatformUser(userId, userEditForm);
    } catch (ResponseStatusException exception) {
      if (exception.getStatusCode().value() == HttpStatus.BAD_REQUEST.value()) {
        rejectEditError(bindingResult, exception);
        preparePlatformEditModel(model, user);
        return "admin/user/user-edit";
      }
      throw exception;
    }

    redirectAttributes.addFlashAttribute("message", "ユーザーを保存しました。");
    return "redirect:/admin/users/" + userId;
  }

  @GetMapping("/users")
  @PreAuthorize("hasAuthority('TENANT_MANAGER')")
  public String tenantList(Model model) {
    List<UserListItem> users = userAdminService.findTenantUsers();
    prepareListModel(model, users, "tenant");
    model.addAttribute("newHref", "/users/new");
    return "admin/user/user-list";
  }

  @GetMapping("/users/new")
  @PreAuthorize("hasAuthority('TENANT_MANAGER')")
  public String tenantNewForm(Model model) {
    model.addAttribute("userForm", UserForm.forCompany(null));
    prepareTenantFormModel(model);
    return "admin/user/user-form";
  }

  @PostMapping("/users")
  @PreAuthorize("hasAuthority('TENANT_MANAGER')")
  public String tenantCreate(
      @Valid @ModelAttribute("userForm") UserForm userForm,
      BindingResult bindingResult,
      Model model,
      RedirectAttributes redirectAttributes) {
    if (bindingResult.hasErrors()) {
      prepareTenantFormModel(model);
      return "admin/user/user-form";
    }

    Long userId;
    try {
      userId = userAdminService.createTenantUser(userForm);
    } catch (ResponseStatusException exception) {
      if (exception.getStatusCode().value() == HttpStatus.BAD_REQUEST.value()) {
        rejectCreateError(bindingResult, exception);
        prepareTenantFormModel(model);
        return "admin/user/user-form";
      }
      throw exception;
    }

    redirectAttributes.addFlashAttribute("message", "ユーザーを登録しました。");
    return "redirect:/users/" + userId;
  }

  @GetMapping("/users/{userId}")
  @PreAuthorize("hasAuthority('TENANT_MANAGER')")
  public String tenantDetail(@PathVariable Long userId, Model model) {
    UserDetail user = userAdminService.findTenantUserDetail(userId);
    prepareDetailModel(
        model, user, false, userAdminService.findTenantUserEditForm(userId).permissionSetCodes());
    return "admin/user/user-detail";
  }

  @GetMapping("/users/{userId}/edit")
  @PreAuthorize("hasAuthority('TENANT_MANAGER')")
  public String tenantEditForm(@PathVariable Long userId, Model model) {
    UserEditTarget user = userAdminService.findTenantUserEditTarget(userId);
    model.addAttribute("userEditForm", userAdminService.findTenantUserEditForm(userId));
    prepareTenantEditModel(model, user);
    return "admin/user/user-edit";
  }

  @PostMapping("/users/{userId}/edit")
  @PreAuthorize("hasAuthority('TENANT_MANAGER')")
  public String tenantUpdate(
      @PathVariable Long userId,
      @Valid @ModelAttribute("userEditForm") UserEditForm userEditForm,
      BindingResult bindingResult,
      Model model,
      RedirectAttributes redirectAttributes) {
    UserEditTarget user = userAdminService.findTenantUserEditTarget(userId);
    if (bindingResult.hasErrors()) {
      prepareTenantEditModel(model, user);
      return "admin/user/user-edit";
    }

    try {
      userAdminService.updateTenantUser(userId, userEditForm);
    } catch (ResponseStatusException exception) {
      if (exception.getStatusCode().value() == HttpStatus.BAD_REQUEST.value()) {
        rejectEditError(bindingResult, exception);
        prepareTenantEditModel(model, user);
        return "admin/user/user-edit";
      }
      throw exception;
    }

    redirectAttributes.addFlashAttribute("message", "ユーザーを保存しました。");
    return "redirect:/users/" + userId;
  }

  /**
   * 一覧の表示に使う値を入れる。
   *
   * @param listMode operator（運営のユーザー）・company（WorkOps管理者が開いた会社のユーザー）・tenant（自社のユーザー）
   */
  private void prepareListModel(Model model, List<UserListItem> users, String listMode) {
    model.addAttribute("users", users);
    model.addAttribute("listMode", listMode);
    model.addAttribute("detailBase", "tenant".equals(listMode) ? "/users/" : "/admin/users/");
  }

  /** WorkOps管理者の登録画面。失敗して戻るときは、送られた区分で運営か会社かを決める。 */
  private void preparePlatformFormModel(Model model, UserForm userForm) {
    if (userForm.companyId() == null) {
      prepareOperatorFormModel(model);
      return;
    }
    prepareCompanyFormModel(model, userAdminService.findActiveCompany(userForm.companyId()));
  }

  private void prepareOperatorFormModel(Model model) {
    model.addAttribute("formMode", "operator");
    model.addAttribute("formAction", "/admin/users");
    model.addAttribute("cancelHref", "/admin/users");
  }

  private void prepareCompanyFormModel(Model model, CompanySelectOption company) {
    model.addAttribute("formMode", "company");
    model.addAttribute("company", company);
    model.addAttribute("formAction", "/admin/users");
    model.addAttribute("cancelHref", "/admin/companies/" + company.id() + "/users");
    model.addAttribute(
        "departments", userAdminService.findActiveDepartmentsByCompanyId(company.id()));
  }

  private void prepareTenantFormModel(Model model) {
    model.addAttribute("formMode", "tenant");
    model.addAttribute("formAction", "/users");
    model.addAttribute("cancelHref", "/users");
    model.addAttribute("departments", userAdminService.findTenantActiveDepartments());
  }

  private void prepareDetailModel(
      Model model, UserDetail user, boolean platformAdmin, List<String> permissionSetCodes) {
    model.addAttribute("user", user);
    model.addAttribute("platformAdmin", platformAdmin);
    model.addAttribute("permissionSetCodes", permissionSetCodes);
    model.addAttribute("listHref", listHref(platformAdmin, user.companyId()));
    model.addAttribute(
        "editHref",
        platformAdmin ? "/admin/users/" + user.id() + "/edit" : "/users/" + user.id() + "/edit");
  }

  private void preparePlatformEditModel(Model model, UserEditTarget user) {
    model.addAttribute("user", user);
    model.addAttribute("platformAdmin", true);
    model.addAttribute("listHref", listHref(true, user.companyId()));
    model.addAttribute("formAction", "/admin/users/" + user.id() + "/edit");
    model.addAttribute("cancelHref", "/admin/users/" + user.id());
    model.addAttribute(
        "departments", userAdminService.findActiveDepartmentsByCompanyId(user.companyId()));
  }

  private void prepareTenantEditModel(Model model, UserEditTarget user) {
    model.addAttribute("user", user);
    model.addAttribute("platformAdmin", false);
    model.addAttribute("listHref", "/users");
    model.addAttribute("formAction", "/users/" + user.id() + "/edit");
    model.addAttribute("cancelHref", "/users/" + user.id());
    model.addAttribute("departments", userAdminService.findTenantActiveDepartments());
  }

  /** パンくずの「ユーザー」の行き先。WorkOps管理者は、会社のユーザーなら会社ごとの一覧へ戻す。 */
  private static String listHref(boolean platformAdmin, Long companyId) {
    if (!platformAdmin) {
      return "/users";
    }
    return companyId == null ? "/admin/users" : "/admin/companies/" + companyId + "/users";
  }

  private void rejectCreateError(BindingResult bindingResult, ResponseStatusException exception) {
    String reason = exception.getReason();
    if ("ユーザー名は既に使用されています。".equals(reason)) {
      bindingResult.rejectValue("username", "duplicate", reason);
      return;
    }
    if ("メールアドレスは既に使用されています。".equals(reason)) {
      bindingResult.rejectValue("email", "duplicate", reason);
      return;
    }
    if ("所属部署が見つかりません。".equals(reason)) {
      bindingResult.rejectValue("departmentId", "invalid", reason);
      return;
    }
    bindingResult.reject("invalid", reason);
  }

  private void rejectEditError(BindingResult bindingResult, ResponseStatusException exception) {
    String reason = exception.getReason();
    if ("メールアドレスは既に使用されています。".equals(reason)) {
      bindingResult.rejectValue("email", "duplicate", reason);
      return;
    }
    if ("所属部署が見つかりません。".equals(reason) || "運営のユーザーには所属部署を指定できません。".equals(reason)) {
      bindingResult.rejectValue("departmentId", "invalid", reason);
      return;
    }
    if ("権限セットを選択してください。".equals(reason)
        || "運営のユーザーに付けられる権限は WorkOps管理者だけです。".equals(reason)
        || "会社のユーザーに WorkOps管理者は付けられません。".equals(reason)
        || "テナント管理者は1人以上必要です。".equals(reason)) {
      bindingResult.rejectValue("permissionSetCodes", "invalid", reason);
      return;
    }
    bindingResult.reject("invalid", reason);
  }
}
