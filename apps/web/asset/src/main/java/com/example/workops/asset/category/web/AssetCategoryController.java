package com.example.workops.asset.category.web;

import com.example.workops.asset.category.form.AssetCategoryForm;
import com.example.workops.asset.category.form.AssetCategorySearchForm;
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

/**
 * 資産分類の一覧と、一覧の上のダイアログで行う登録・編集・削除・復活を扱うController。
 *
 * <p>入力に誤りがあったときは、一覧を表示し直し、ダイアログを開いた状態で返す（デザインシステムの「入力用のダイアログ」）。
 */
@Controller
public class AssetCategoryController {

  private static final String LIST_VIEW = "asset/category/asset-category-list";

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
    prepareListModel(model, assetCategorySearchForm, AssetCategoryForm.empty(), null, null);
    return LIST_VIEW;
  }

  @PostMapping("/masters/asset-categories")
  @PreAuthorize("hasAuthority('ASSET_MANAGER')")
  public String create(
      @Valid @ModelAttribute("assetCategoryForm")
          AssetCategoryForm assetCategoryForm,
      BindingResult bindingResult,
      Model model,
      RedirectAttributes redirectAttributes) {
    if (!bindingResult.hasErrors()
        && assetCategoryService.isDuplicateCodeForCreate(assetCategoryForm.code())) {
      bindingResult.rejectValue("code", "duplicate", "資産分類コードは既に使用されています。");
    }
    if (bindingResult.hasErrors()) {
      prepareListModel(
          model, new AssetCategorySearchForm(false), assetCategoryForm, "create", null);
      return LIST_VIEW;
    }

    assetCategoryService.create(assetCategoryForm);
    redirectAttributes.addFlashAttribute("message", "資産分類を登録しました。");
    return "redirect:/masters/asset-categories";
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
      prepareListModel(model, new AssetCategorySearchForm(false), assetCategoryForm, "edit", id);
      return LIST_VIEW;
    }

    assetCategoryService.update(id, assetCategoryForm);
    redirectAttributes.addFlashAttribute("message", "資産分類を保存しました。");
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

  /**
   * 一覧の表示に使う値を入れる。
   *
   * @param dialogMode 開いた状態で返すダイアログ（create・edit）。開かないときは null
   * @param assetCategoryId 編集のダイアログで開く資産分類。登録・開かないときは null
   */
  private void prepareListModel(
      Model model,
      AssetCategorySearchForm assetCategorySearchForm,
      AssetCategoryForm assetCategoryForm,
      String dialogMode,
      Long assetCategoryId) {
    if (!model.containsAttribute("assetCategorySearchForm")) {
      model.addAttribute("assetCategorySearchForm", assetCategorySearchForm);
    }
    model.addAttribute("assetCategories", assetCategoryService.findList(assetCategorySearchForm));
    model.addAttribute("assetCategoryForm", assetCategoryForm);
    model.addAttribute("dialogMode", dialogMode);
    model.addAttribute("assetCategoryId", assetCategoryId);
  }
}
