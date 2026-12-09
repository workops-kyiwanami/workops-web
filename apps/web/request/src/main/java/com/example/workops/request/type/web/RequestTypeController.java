package com.example.workops.request.type.web;

import com.example.workops.request.type.form.RequestTypeForm;
import com.example.workops.request.type.form.RequestTypeSearchForm;
import com.example.workops.request.type.service.RequestTypeService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * 申請種別の一覧と、一覧の上のダイアログで行う登録・編集・削除・復活を扱うController。
 *
 * <p>入力に誤りがあったときは、一覧を表示し直し、ダイアログを開いた状態で返す（デザインシステムの「入力用のダイアログ」）。
 */
@Controller
public class RequestTypeController {

  private static final String LIST_VIEW = "request/type/request-type-list";

  private final RequestTypeService requestTypeService;

  public RequestTypeController(RequestTypeService requestTypeService) {
    this.requestTypeService = requestTypeService;
  }

  @GetMapping("/masters/request-types")
  @PreAuthorize("hasAuthority('REQUEST_MANAGER')")
  public String list(
      @ModelAttribute("requestTypeSearchForm")
          RequestTypeSearchForm requestTypeSearchForm,
      Model model) {
    prepareListModel(model, requestTypeSearchForm, RequestTypeForm.empty(), null, null);
    return LIST_VIEW;
  }

  @PostMapping("/masters/request-types")
  @PreAuthorize("hasAuthority('REQUEST_MANAGER')")
  public String create(
      @Valid @ModelAttribute("requestTypeForm") RequestTypeForm requestTypeForm,
      BindingResult bindingResult,
      Model model,
      RedirectAttributes redirectAttributes) {
    if (!bindingResult.hasErrors()
        && requestTypeService.isDuplicateCodeForCreate(requestTypeForm.code())) {
      bindingResult.rejectValue("code", "duplicate", "申請種別コードは既に使用されています。");
    }
    if (bindingResult.hasErrors()) {
      prepareListModel(model, new RequestTypeSearchForm(false), requestTypeForm, "create", null);
      return LIST_VIEW;
    }

    requestTypeService.create(requestTypeForm);
    redirectAttributes.addFlashAttribute("message", "申請種別を登録しました。");
    return "redirect:/masters/request-types";
  }

  @PostMapping("/masters/request-types/{id}")
  @PreAuthorize("hasAuthority('REQUEST_MANAGER')")
  public String update(
      @PathVariable Long id,
      @Valid @ModelAttribute("requestTypeForm") RequestTypeForm requestTypeForm,
      BindingResult bindingResult,
      Model model,
      RedirectAttributes redirectAttributes) {
    requestTypeService.findForEdit(id);
    if (bindingResult.hasErrors()) {
      prepareListModel(model, new RequestTypeSearchForm(false), requestTypeForm, "edit", id);
      return LIST_VIEW;
    }

    requestTypeService.update(id, requestTypeForm);
    redirectAttributes.addFlashAttribute("message", "申請種別を保存しました。");
    return "redirect:/masters/request-types";
  }

  @PostMapping("/masters/request-types/{id}/delete")
  @PreAuthorize("hasAuthority('REQUEST_MANAGER')")
  public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes) {
    requestTypeService.delete(id);
    redirectAttributes.addFlashAttribute("message", "申請種別を削除しました。");
    return "redirect:/masters/request-types";
  }

  @PostMapping("/masters/request-types/{id}/restore")
  @PreAuthorize("hasAuthority('REQUEST_MANAGER')")
  public String restore(@PathVariable Long id, RedirectAttributes redirectAttributes) {
    requestTypeService.restore(id);
    redirectAttributes.addFlashAttribute("message", "申請種別を復活しました。");
    return "redirect:/masters/request-types";
  }

  /**
   * 一覧の表示に使う値を入れる。
   *
   * @param dialogMode 開いた状態で返すダイアログ（create・edit）。開かないときは null
   * @param requestTypeId 編集のダイアログで開く申請種別。登録・開かないときは null
   */
  private void prepareListModel(
      Model model,
      RequestTypeSearchForm requestTypeSearchForm,
      RequestTypeForm requestTypeForm,
      String dialogMode,
      Long requestTypeId) {
    if (!model.containsAttribute("requestTypeSearchForm")) {
      model.addAttribute("requestTypeSearchForm", requestTypeSearchForm);
    }
    model.addAttribute("requestTypes", requestTypeService.findList(requestTypeSearchForm));
    model.addAttribute("requestTypeForm", requestTypeForm);
    model.addAttribute("dialogMode", dialogMode);
    model.addAttribute("requestTypeId", requestTypeId);
  }
}
