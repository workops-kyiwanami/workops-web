package com.example.workops.request.type.web;

import com.example.workops.request.type.form.RequestTypeForm;
import com.example.workops.request.type.form.RequestTypeSearchForm;
import com.example.workops.request.type.model.RequestTypeDetail;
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

/** 申請種別マスタ管理画面を表示するController。 */
@Controller
public class RequestTypeController {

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
    model.addAttribute(
        "requestTypes", requestTypeService.findList(requestTypeSearchForm));
    return "request/type/request-type-list";
  }

  @GetMapping("/masters/request-types/new")
  @PreAuthorize("hasAuthority('REQUEST_MANAGER')")
  public String newForm(Model model) {
    model.addAttribute("requestTypeForm", RequestTypeForm.empty());
    prepareFormModel(model, false, null);
    return "request/type/request-type-form";
  }

  @PostMapping("/masters/request-types")
  @PreAuthorize("hasAuthority('REQUEST_MANAGER')")
  public String create(
      @Valid @ModelAttribute("requestTypeForm") RequestTypeForm requestTypeForm,
      BindingResult bindingResult,
      Model model,
      RedirectAttributes redirectAttributes) {
    if (bindingResult.hasErrors()) {
      prepareFormModel(model, false, null);
      return "request/type/request-type-form";
    }
    if (requestTypeService.isDuplicateCodeForCreate(requestTypeForm.code())) {
      bindingResult.rejectValue("code", "duplicate", "申請種別コードは既に使用されています。");
      prepareFormModel(model, false, null);
      return "request/type/request-type-form";
    }

    requestTypeService.create(requestTypeForm);
    redirectAttributes.addFlashAttribute("message", "申請種別を登録しました。");
    return "redirect:/masters/request-types";
  }

  @GetMapping("/masters/request-types/{id}/edit")
  @PreAuthorize("hasAuthority('REQUEST_MANAGER')")
  public String editForm(@PathVariable Long id, Model model) {
    RequestTypeDetail requestType = requestTypeService.findForEdit(id);
    model.addAttribute("requestTypeForm", RequestTypeForm.from(requestType));
    prepareFormModel(model, true, id);
    return "request/type/request-type-form";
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
      prepareFormModel(model, true, id);
      return "request/type/request-type-form";
    }

    requestTypeService.update(id, requestTypeForm);
    redirectAttributes.addFlashAttribute("message", "申請種別を更新しました。");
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

  private void prepareFormModel(Model model, boolean edit, Long requestTypeId) {
    model.addAttribute("edit", edit);
    model.addAttribute("requestTypeId", requestTypeId);
  }
}
