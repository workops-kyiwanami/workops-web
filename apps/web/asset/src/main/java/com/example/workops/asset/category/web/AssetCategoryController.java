package com.example.workops.asset.category.web;

import com.example.workops.asset.category.form.AssetCategoryForm;
import com.example.workops.asset.category.form.AssetCategorySearchForm;
import com.example.workops.asset.category.model.AssetCategoryDetail;
import com.example.workops.asset.category.service.AssetCategoryService;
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

/** 資産分類マスタ管理画面を表示するController。 */
@Controller
public class AssetCategoryController {

  private final AssetCategoryService assetCategoryService;

  public AssetCategoryController(AssetCategoryService assetCategoryService) {
    this.assetCategoryService = assetCategoryService;
  }

  @GetMapping("/masters/asset-categories")
  @PreAuthorize("hasAuthority('ASSET_MANAGER')")
  public String list(
      @ModelAttribute("assetCategorySearchForm")
          AssetCategorySearchForm assetCategorySearchForm,
      Model model) {
    model.addAttribute(
        "assetCategories", assetCategoryService.findList(assetCategorySearchForm));
    return "asset/category/asset-category-list";
  }

  @GetMapping("/masters/asset-categories/new")
  @PreAuthorize("hasAuthority('ASSET_MANAGER')")
  public String newForm(Model model) {
    model.addAttribute("assetCategoryForm", AssetCategoryForm.empty());
    prepareFormModel(model, false, null);
    return "asset/category/asset-category-form";
  }

  @PostMapping("/masters/asset-categories")
  @PreAuthorize("hasAuthority('ASSET_MANAGER')")
  public String create(
      @Valid @ModelAttribute("assetCategoryForm")
          AssetCategoryForm assetCategoryForm,
      BindingResult bindingResult,
      Model model,
      RedirectAttributes redirectAttributes) {
    if (bindingResult.hasErrors()) {
      prepareFormModel(model, false, null);
      return "asset/category/asset-category-form";
    }
    if (assetCategoryService.isDuplicateCodeForCreate(assetCategoryForm.code())) {
      bindingResult.rejectValue("code", "duplicate", "資産分類コードは既に使用されています。");
      prepareFormModel(model, false, null);
      return "asset/category/asset-category-form";
    }

    assetCategoryService.create(assetCategoryForm);
    redirectAttributes.addFlashAttribute("message", "資産分類を登録しました。");
    return "redirect:/masters/asset-categories";
  }

  @GetMapping("/masters/asset-categories/{id}/edit")
  @PreAuthorize("hasAuthority('ASSET_MANAGER')")
  public String editForm(@PathVariable Long id, Model model) {
    AssetCategoryDetail assetCategory = assetCategoryService.findForEdit(id);
    model.addAttribute("assetCategoryForm", AssetCategoryForm.from(assetCategory));
    prepareFormModel(model, true, id);
    return "asset/category/asset-category-form";
  }

  @PostMapping("/masters/asset-categories/{id}")
  @PreAuthorize("hasAuthority('ASSET_MANAGER')")
  public String update(
      @PathVariable Long id,
      @Valid @ModelAttribute("assetCategoryForm")
          AssetCategoryForm assetCategoryForm,
      BindingResult bindingResult,
      Model model,
      RedirectAttributes redirectAttributes) {
    assetCategoryService.findForEdit(id);
    if (bindingResult.hasErrors()) {
      prepareFormModel(model, true, id);
      return "asset/category/asset-category-form";
    }

    assetCategoryService.update(id, assetCategoryForm);
    redirectAttributes.addFlashAttribute("message", "資産分類を更新しました。");
    return "redirect:/masters/asset-categories";
  }

  @PostMapping("/masters/asset-categories/{id}/delete")
  @PreAuthorize("hasAuthority('ASSET_MANAGER')")
  public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes) {
    assetCategoryService.delete(id);
    redirectAttributes.addFlashAttribute("message", "資産分類を削除しました。");
    return "redirect:/masters/asset-categories";
  }

  @PostMapping("/masters/asset-categories/{id}/restore")
  @PreAuthorize("hasAuthority('ASSET_MANAGER')")
  public String restore(@PathVariable Long id, RedirectAttributes redirectAttributes) {
    assetCategoryService.restore(id);
    redirectAttributes.addFlashAttribute("message", "資産分類を復活しました。");
    return "redirect:/masters/asset-categories";
  }

  private void prepareFormModel(Model model, boolean edit, Long assetCategoryId) {
    model.addAttribute("edit", edit);
    model.addAttribute("assetCategoryId", assetCategoryId);
  }
}
