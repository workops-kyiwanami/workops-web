package com.example.workops.asset.intake.web;

import com.example.workops.asset.intake.form.AssetIntakeForm;
import com.example.workops.asset.intake.service.AssetIntakeCommandService;
import com.example.workops.asset.service.AssetCommandService;
import com.example.workops.asset.service.AssetQueryService;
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

/** 購買から届いた資産の候補（資産登録待ち）を確定するController。 */
@Controller
public class AssetIntakeController {

  private final AssetIntakeCommandService assetIntakeCommandService;
  private final AssetCommandService assetCommandService;
  private final AssetQueryService assetQueryService;

  public AssetIntakeController(
      AssetIntakeCommandService assetIntakeCommandService,
      AssetCommandService assetCommandService,
      AssetQueryService assetQueryService) {
    this.assetIntakeCommandService = assetIntakeCommandService;
    this.assetCommandService = assetCommandService;
    this.assetQueryService = assetQueryService;
  }

  @GetMapping("/asset-intakes")
  @PreAuthorize("hasAnyAuthority('ASSET_EDITOR','ASSET_MANAGER')")
  public String list(Model model) {
    model.addAttribute("intakes", assetIntakeCommandService.findPendingList());
    return "asset/intake/list";
  }

  @GetMapping("/asset-intakes/{id}/confirm")
  @PreAuthorize("hasAnyAuthority('ASSET_EDITOR','ASSET_MANAGER')")
  public String confirmForm(@PathVariable Long id, Model model) {
    model.addAttribute("assetIntakeForm", AssetIntakeForm.empty());
    prepareFormModel(id, model);
    return "asset/intake/confirm";
  }

  @PostMapping("/asset-intakes/{id}/confirm")
  @PreAuthorize("hasAnyAuthority('ASSET_EDITOR','ASSET_MANAGER')")
  public String confirm(
      @PathVariable Long id,
      @Valid @ModelAttribute("assetIntakeForm") AssetIntakeForm assetIntakeForm,
      BindingResult bindingResult,
      Model model,
      RedirectAttributes redirectAttributes) {
    if (!bindingResult.hasFieldErrors("code")
        && assetCommandService.isDuplicateCodeForCreate(assetIntakeForm.code())) {
      bindingResult.rejectValue("code", "duplicate", "資産コードは既に使用されています。");
    }
    if (bindingResult.hasErrors()) {
      prepareFormModel(id, model);
      return "asset/intake/confirm";
    }
    Long assetId = assetIntakeCommandService.confirm(id, assetIntakeForm);
    redirectAttributes.addFlashAttribute("message", "資産を登録しました。");
    return "redirect:/assets/" + assetId;
  }

  private void prepareFormModel(Long id, Model model) {
    model.addAttribute("intake", assetIntakeCommandService.findPending(id));
    model.addAttribute("assetCategoryOptions", assetQueryService.findAssetCategoryOptions());
    model.addAttribute("departmentOptions", assetQueryService.findDepartmentOptions());
  }
}
