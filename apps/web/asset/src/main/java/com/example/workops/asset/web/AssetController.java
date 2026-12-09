package com.example.workops.asset.web;

import com.example.workops.asset.form.AssetForm;
import com.example.workops.asset.form.AssetSearchForm;
import com.example.workops.asset.form.AssetStatusForm;
import com.example.workops.asset.model.AssetDetail;
import com.example.workops.asset.service.AssetCommandService;
import com.example.workops.asset.service.AssetQueryService;
import jakarta.servlet.http.HttpServletRequest;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** 資産一覧と資産詳細を表示するController。 */
@Controller
public class AssetController {

  private final AssetQueryService assetQueryService;
  private final AssetCommandService assetCommandService;

  public AssetController(
      AssetQueryService assetQueryService, AssetCommandService assetCommandService) {
    this.assetQueryService = assetQueryService;
    this.assetCommandService = assetCommandService;
  }

  @GetMapping("/assets")
  @PreAuthorize("hasAnyAuthority('ASSET_VIEWER','ASSET_EDITOR','ASSET_MANAGER')")
  public String list(
      @ModelAttribute("assetSearchForm") AssetSearchForm assetSearchForm,
      HttpServletRequest request,
      Model model) {
    model.addAttribute("assets", assetQueryService.findList(assetSearchForm));
    model.addAttribute("canCreate", assetQueryService.canCreateAsset());
    // 一覧の行で状態を選んだら、絞り込みの条件ごと一覧に戻すため、今の一覧のパスを渡す
    model.addAttribute(
        "listPath",
        request.getQueryString() == null ? "/assets" : "/assets?" + request.getQueryString());
    model.addAttribute("assetCategoryOptions", assetQueryService.findAssetCategoryOptions());
    model.addAttribute("departmentOptions", assetQueryService.findDepartmentOptions());
    model.addAttribute("statusOptions", assetQueryService.findStatusOptions());
    return "asset/list";
  }

  @GetMapping("/assets/new")
  @PreAuthorize("hasAnyAuthority('ASSET_EDITOR','ASSET_MANAGER')")
  public String newForm(Model model) {
    model.addAttribute("assetForm", AssetForm.empty());
    prepareFormModel(model, false, null);
    return "asset/form";
  }

  @PostMapping("/assets")
  @PreAuthorize("hasAnyAuthority('ASSET_EDITOR','ASSET_MANAGER')")
  public String create(
      @Valid @ModelAttribute("assetForm") AssetForm assetForm,
      BindingResult bindingResult,
      Model model,
      RedirectAttributes redirectAttributes) {
    if (bindingResult.hasErrors()) {
      prepareFormModel(model, false, null);
      return "asset/form";
    }
    if (assetCommandService.isDuplicateCodeForCreate(assetForm.code())) {
      bindingResult.rejectValue("code", "duplicate", "資産コードは既に使用されています。");
      prepareFormModel(model, false, null);
      return "asset/form";
    }

    Long assetId = assetCommandService.createAsset(assetForm);
    redirectAttributes.addFlashAttribute("message", "資産を登録しました。");
    return "redirect:/assets/" + assetId;
  }

  @GetMapping("/assets/{id}")
  @PreAuthorize("hasAnyAuthority('ASSET_VIEWER','ASSET_EDITOR','ASSET_MANAGER')")
  public String detail(@PathVariable Long id, Model model) {
    prepareDetailModel(model, id);
    return "asset/detail";
  }

  @GetMapping("/assets/{id}/edit")
  @PreAuthorize("hasAnyAuthority('ASSET_EDITOR','ASSET_MANAGER')")
  public String editForm(@PathVariable Long id, Model model) {
    AssetDetail asset = assetCommandService.findAssetForEdit(id);
    model.addAttribute("assetForm", AssetForm.from(asset));
    prepareFormModel(model, true, id);
    return "asset/form";
  }

  @PostMapping("/assets/{id}")
  @PreAuthorize("hasAnyAuthority('ASSET_EDITOR','ASSET_MANAGER')")
  public String update(
      @PathVariable Long id,
      @Valid @ModelAttribute("assetForm") AssetForm assetForm,
      BindingResult bindingResult,
      Model model,
      RedirectAttributes redirectAttributes) {
    assetCommandService.findAssetForEdit(id);
    if (bindingResult.hasErrors()) {
      prepareFormModel(model, true, id);
      return "asset/form";
    }
    if (assetCommandService.isDuplicateCodeForUpdate(id, assetForm.code())) {
      bindingResult.rejectValue("code", "duplicate", "資産コードは既に使用されています。");
      prepareFormModel(model, true, id);
      return "asset/form";
    }

    assetCommandService.updateAsset(id, assetForm);
    redirectAttributes.addFlashAttribute("message", "資産を保存しました。");
    return "redirect:/assets/" + id;
  }

  /**
   * 一覧の行または詳細の状態の選択欄で選んだ状態を保存する。状態は元に戻せるため確認を挟まない。
   *
   * @param returnTo 保存後に戻る画面。一覧（絞り込みの条件つき）から変えたときは一覧のパスが届く
   */
  @PostMapping("/assets/{id}/status")
  @PreAuthorize("hasAnyAuthority('ASSET_EDITOR','ASSET_MANAGER')")
  public String updateStatus(
      @PathVariable Long id,
      @Valid @ModelAttribute("assetStatusForm") AssetStatusForm assetStatusForm,
      BindingResult bindingResult,
      @RequestParam(name = "returnTo", defaultValue = "") String returnTo,
      RedirectAttributes redirectAttributes) {
    if (bindingResult.hasErrors()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "状態を選択してください。");
    }

    assetCommandService.updateStatus(id, assetStatusForm);
    redirectAttributes.addFlashAttribute("message", "資産の状態を保存しました。");
    // 戻り先は資産の画面に限る（ほかのサイトへ飛ばさない）
    boolean toList = returnTo.equals("/assets") || returnTo.startsWith("/assets?");
    return "redirect:" + (toList ? returnTo : "/assets/" + id);
  }

  @PostMapping("/assets/{id}/delete")
  @PreAuthorize("hasAuthority('ASSET_MANAGER')")
  public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes) {
    assetCommandService.deleteAsset(id);
    redirectAttributes.addFlashAttribute("message", "資産を削除しました。");
    return "redirect:/assets";
  }

  private void prepareFormModel(Model model, boolean edit, Long assetId) {
    model.addAttribute("assetCategoryOptions", assetQueryService.findAssetCategoryOptions());
    model.addAttribute("departmentOptions", assetQueryService.findDepartmentOptions());
    model.addAttribute("edit", edit);
    model.addAttribute("assetId", assetId);
  }

  /** 資産詳細の表示に使う値を入れる。 */
  private void prepareDetailModel(Model model, Long id) {
    AssetDetail asset = assetQueryService.findDetail(id);
    model.addAttribute("asset", asset);
    model.addAttribute("canEdit", assetQueryService.canEditAsset(asset));
    model.addAttribute("canChangeStatus", assetQueryService.canChangeStatus(asset));
    model.addAttribute("canDelete", assetQueryService.canDeleteAsset(asset));
    model.addAttribute("statusOptions", assetQueryService.findStatusOptions());
  }
}
