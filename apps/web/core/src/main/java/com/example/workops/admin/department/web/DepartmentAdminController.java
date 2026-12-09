package com.example.workops.admin.department.web;

import com.example.workops.admin.department.form.DepartmentForm;
import com.example.workops.admin.department.form.DepartmentSearchForm;
import com.example.workops.admin.department.model.DepartmentListPage;
import com.example.workops.admin.department.service.DepartmentAdminService;
import jakarta.validation.Valid;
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

/**
 * 部署一覧と、一覧の上のダイアログで行う登録・編集・削除を扱うController。
 *
 * <p>部署は項目が少ないため、登録・編集の画面を持たない（デザインシステムの「入力用のダイアログ」）。
 * 入力に誤りがあったときは、一覧を表示し直し、ダイアログを開いた状態で返す。
 */
@Controller
public class DepartmentAdminController {

  private static final String LIST_VIEW = "admin/department/department-list";

  private final DepartmentAdminService departmentAdminService;

  public DepartmentAdminController(DepartmentAdminService departmentAdminService) {
    this.departmentAdminService = departmentAdminService;
  }

  @GetMapping("/admin/companies/{companyId}/departments")
  @PreAuthorize("hasAuthority('PLATFORM_ADMIN')")
  public String platformList(
      @PathVariable Long companyId,
      @ModelAttribute("departmentSearchForm") DepartmentSearchForm departmentSearchForm,
      Model model) {
    DepartmentListPage departmentListPage =
        departmentAdminService.findPlatformDepartmentList(companyId, departmentSearchForm);
    prepareListModel(model, departmentListPage, true, DepartmentForm.empty(), null, null);
    return LIST_VIEW;
  }

  @PostMapping("/admin/companies/{companyId}/departments")
  @PreAuthorize("hasAuthority('PLATFORM_ADMIN')")
  public String platformCreate(
      @PathVariable Long companyId,
      @Valid @ModelAttribute("departmentForm") DepartmentForm departmentForm,
      BindingResult bindingResult,
      Model model,
      RedirectAttributes redirectAttributes) {
    if (!bindingResult.hasErrors()) {
      try {
        departmentAdminService.createPlatformDepartment(companyId, departmentForm);
        redirectAttributes.addFlashAttribute("message", "部署を登録しました。");
        return "redirect:/admin/companies/{companyId}/departments";
      } catch (ResponseStatusException exception) {
        rejectDuplicateCode(bindingResult, exception);
      }
    }
    prepareListModel(
        model, platformListPage(companyId), true, departmentForm, "create", null);
    return LIST_VIEW;
  }

  @PostMapping("/admin/companies/{companyId}/departments/{departmentId}")
  @PreAuthorize("hasAuthority('PLATFORM_ADMIN')")
  public String platformUpdate(
      @PathVariable Long companyId,
      @PathVariable Long departmentId,
      @Valid @ModelAttribute("departmentForm") DepartmentForm departmentForm,
      BindingResult bindingResult,
      Model model,
      RedirectAttributes redirectAttributes) {
    departmentAdminService.findPlatformDepartmentForEdit(companyId, departmentId);
    if (bindingResult.hasErrors()) {
      prepareListModel(
          model, platformListPage(companyId), true, departmentForm, "edit", departmentId);
      return LIST_VIEW;
    }

    departmentAdminService.updatePlatformDepartment(companyId, departmentId, departmentForm);
    redirectAttributes.addFlashAttribute("message", "部署を保存しました。");
    return "redirect:/admin/companies/{companyId}/departments";
  }

  @PostMapping("/admin/companies/{companyId}/departments/{departmentId}/delete")
  @PreAuthorize("hasAuthority('PLATFORM_ADMIN')")
  public String platformDelete(
      @PathVariable Long companyId,
      @PathVariable Long departmentId,
      RedirectAttributes redirectAttributes) {
    departmentAdminService.deletePlatformDepartment(companyId, departmentId);
    redirectAttributes.addFlashAttribute("message", "部署を削除しました。");
    return "redirect:/admin/companies/{companyId}/departments";
  }

  @GetMapping("/departments")
  @PreAuthorize("hasAuthority('TENANT_MANAGER')")
  public String tenantList(
      @ModelAttribute("departmentSearchForm") DepartmentSearchForm departmentSearchForm,
      Model model) {
    DepartmentListPage departmentListPage =
        departmentAdminService.findTenantDepartmentList(departmentSearchForm);
    prepareListModel(model, departmentListPage, false, DepartmentForm.empty(), null, null);
    return LIST_VIEW;
  }

  @PostMapping("/departments")
  @PreAuthorize("hasAuthority('TENANT_MANAGER')")
  public String tenantCreate(
      @Valid @ModelAttribute("departmentForm") DepartmentForm departmentForm,
      BindingResult bindingResult,
      Model model,
      RedirectAttributes redirectAttributes) {
    if (!bindingResult.hasErrors()) {
      try {
        departmentAdminService.createTenantDepartment(departmentForm);
        redirectAttributes.addFlashAttribute("message", "部署を登録しました。");
        return "redirect:/departments";
      } catch (ResponseStatusException exception) {
        rejectDuplicateCode(bindingResult, exception);
      }
    }
    prepareListModel(model, tenantListPage(), false, departmentForm, "create", null);
    return LIST_VIEW;
  }

  @PostMapping("/departments/{departmentId}")
  @PreAuthorize("hasAuthority('TENANT_MANAGER')")
  public String tenantUpdate(
      @PathVariable Long departmentId,
      @Valid @ModelAttribute("departmentForm") DepartmentForm departmentForm,
      BindingResult bindingResult,
      Model model,
      RedirectAttributes redirectAttributes) {
    departmentAdminService.findTenantDepartmentForEdit(departmentId);
    if (bindingResult.hasErrors()) {
      prepareListModel(model, tenantListPage(), false, departmentForm, "edit", departmentId);
      return LIST_VIEW;
    }

    departmentAdminService.updateTenantDepartment(departmentId, departmentForm);
    redirectAttributes.addFlashAttribute("message", "部署を保存しました。");
    return "redirect:/departments";
  }

  @PostMapping("/departments/{departmentId}/delete")
  @PreAuthorize("hasAuthority('TENANT_MANAGER')")
  public String tenantDelete(
      @PathVariable Long departmentId, RedirectAttributes redirectAttributes) {
    departmentAdminService.deleteTenantDepartment(departmentId);
    redirectAttributes.addFlashAttribute("message", "部署を削除しました。");
    return "redirect:/departments";
  }

  private DepartmentListPage platformListPage(Long companyId) {
    return departmentAdminService.findPlatformDepartmentList(
        companyId, new DepartmentSearchForm(false));
  }

  private DepartmentListPage tenantListPage() {
    return departmentAdminService.findTenantDepartmentList(new DepartmentSearchForm(false));
  }

  /** 部署コードの重複（400）だけを部署コードの欄のエラーにする。ほかは呼び出し元へ投げ直す。 */
  private static void rejectDuplicateCode(
      BindingResult bindingResult, ResponseStatusException exception) {
    if (exception.getStatusCode().value() != HttpStatus.BAD_REQUEST.value()) {
      throw exception;
    }
    bindingResult.rejectValue("code", "duplicate", "部署コードは既に使用されています。");
  }

  /**
   * 一覧の表示に使う値を入れる。
   *
   * @param dialogMode 開いた状態で返すダイアログ（create・edit）。開かないときは null
   * @param departmentId 編集のダイアログで開く部署。登録・開かないときは null
   */
  private void prepareListModel(
      Model model,
      DepartmentListPage departmentListPage,
      boolean platformAdmin,
      DepartmentForm departmentForm,
      String dialogMode,
      Long departmentId) {
    String listPath =
        platformAdmin
            ? "/admin/companies/" + departmentListPage.companyId() + "/departments"
            : "/departments";
    if (!model.containsAttribute("departmentSearchForm")) {
      model.addAttribute(
          "departmentSearchForm", new DepartmentSearchForm(departmentListPage.showDeleted()));
    }
    model.addAttribute("departmentListPage", departmentListPage);
    model.addAttribute("platformAdmin", platformAdmin);
    model.addAttribute("departmentForm", departmentForm);
    model.addAttribute("dialogMode", dialogMode);
    model.addAttribute("departmentId", departmentId);
    model.addAttribute("listPath", listPath);
  }
}
