package com.example.workops.asset.category.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.workops.asset.category.form.AssetCategoryForm;
import com.example.workops.asset.category.form.AssetCategorySearchForm;
import com.example.workops.asset.category.model.AssetCategoryDetail;
import com.example.workops.asset.category.model.AssetCategoryListItem;
import com.example.workops.asset.category.service.AssetCategoryService;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

class AssetCategoryControllerTests {

  private final AssetCategoryService assetCategoryService =
      mock(AssetCategoryService.class);
  private final AssetCategoryController controller =
      new AssetCategoryController(assetCategoryService);

  @Test
  void listShowsAssetCategories() {
    AssetCategorySearchForm searchForm = new AssetCategorySearchForm(false);
    when(assetCategoryService.findList(searchForm))
        .thenReturn(List.of(assetCategoryListItem(1L, "CAT01")));
    ExtendedModelMap model = new ExtendedModelMap();

    String view = controller.list(searchForm, model);

    assertThat(view).isEqualTo("asset/category/asset-category-list");
    assertThat(model.asMap())
        .containsEntry("assetCategories", List.of(assetCategoryListItem(1L, "CAT01")));
  }

  @Test
  void newFormShowsEmptyForm() {
    String view = controller.newForm(new ExtendedModelMap());

    assertThat(view).isEqualTo("asset/category/asset-category-form");
  }

  @Test
  void createShowsFormWhenValidationErrors() {
    AssetCategoryForm form = new AssetCategoryForm("CAT01", "資産分類", 1);
    BindingResult bindingResult = new BeanPropertyBindingResult(form, "assetCategoryForm");
    bindingResult.rejectValue("code", "required", "入力必須");

    String view =
        controller.create(
            form, bindingResult, new ExtendedModelMap(), new RedirectAttributesModelMap());

    assertThat(view).isEqualTo("asset/category/asset-category-form");
    assertThat(bindingResult.hasErrors()).isTrue();
  }

  @Test
  void createRejectsDuplicateCode() {
    AssetCategoryForm form = new AssetCategoryForm("CAT01", "資産分類", 1);
    BindingResult bindingResult = new BeanPropertyBindingResult(form, "assetCategoryForm");
    when(assetCategoryService.isDuplicateCodeForCreate(form.code())).thenReturn(true);

    String view =
        controller.create(
            form, bindingResult, new ExtendedModelMap(), new RedirectAttributesModelMap());

    assertThat(view).isEqualTo("asset/category/asset-category-form");
    assertThat(bindingResult.getFieldError("code")).isNotNull();
    assertThat(bindingResult.getFieldError("code").getCode()).isEqualTo("duplicate");
    assertThat(bindingResult.getFieldError("code").getDefaultMessage())
        .isEqualTo("資産分類コードは既に使用されています。");
  }

  @Test
  void createRedirectsAfterSuccess() {
    AssetCategoryForm form = new AssetCategoryForm("CAT01", "資産分類", 1);
    RedirectAttributes redirectAttributes = new RedirectAttributesModelMap();

    String view =
        controller.create(
            form,
            new BeanPropertyBindingResult(form, "assetCategoryForm"),
            new ExtendedModelMap(),
            redirectAttributes);

    assertThat(view).isEqualTo("redirect:/masters/asset-categories");
    assertThat(new java.util.HashMap<String, Object>(redirectAttributes.getFlashAttributes()))
        .containsEntry("message", "資産分類を登録しました。");
  }

  @Test
  void editFormShowsFormModel() {
    when(assetCategoryService.findForEdit(1L))
        .thenReturn(assetCategoryDetail(1L, "CAT01"));
    String view = controller.editForm(1L, new ExtendedModelMap());

    assertThat(view).isEqualTo("asset/category/asset-category-form");
  }

  @Test
  void updateShowsFormWhenValidationErrors() {
    AssetCategoryForm form = new AssetCategoryForm("CAT01", "資産分類", 1);
    BindingResult bindingResult = new BeanPropertyBindingResult(form, "assetCategoryForm");
    bindingResult.rejectValue("name", "required", "入力必須");
    when(assetCategoryService.findForEdit(1L))
        .thenReturn(assetCategoryDetail(1L, "CAT01"));

    String view =
        controller.update(
            1L, form, bindingResult, new ExtendedModelMap(), new RedirectAttributesModelMap());

    assertThat(view).isEqualTo("asset/category/asset-category-form");
    assertThat(bindingResult.hasErrors()).isTrue();
    verify(assetCategoryService, never()).update(1L, form);
  }

  @Test
  void updateRedirectsAfterSuccess() {
    AssetCategoryForm form = new AssetCategoryForm("CAT01", "資産分類", 1);
    BindingResult bindingResult = new BeanPropertyBindingResult(form, "assetCategoryForm");
    when(assetCategoryService.findForEdit(1L))
        .thenReturn(assetCategoryDetail(1L, "CAT01"));
    RedirectAttributes redirectAttributes = new RedirectAttributesModelMap();

    String view =
        controller.update(1L, form, bindingResult, new ExtendedModelMap(), redirectAttributes);

    assertThat(view).isEqualTo("redirect:/masters/asset-categories");
    assertThat(new java.util.HashMap<String, Object>(redirectAttributes.getFlashAttributes()))
        .containsEntry("message", "資産分類を更新しました。");
  }

  @Test
  void deleteRedirectsAfterSuccess() {
    RedirectAttributes redirectAttributes = new RedirectAttributesModelMap();

    String view = controller.delete(1L, redirectAttributes);

    assertThat(view).isEqualTo("redirect:/masters/asset-categories");
    assertThat(new java.util.HashMap<String, Object>(redirectAttributes.getFlashAttributes()))
        .containsEntry("message", "資産分類を削除しました。");
  }

  @Test
  void restoreRedirectsAfterSuccess() {
    RedirectAttributes redirectAttributes = new RedirectAttributesModelMap();

    String view = controller.restore(1L, redirectAttributes);

    assertThat(view).isEqualTo("redirect:/masters/asset-categories");
    assertThat(new java.util.HashMap<String, Object>(redirectAttributes.getFlashAttributes()))
        .containsEntry("message", "資産分類を復活しました。");
  }

  private AssetCategoryListItem assetCategoryListItem(Long id, String code) {
    return new AssetCategoryListItem(
        id,
        code,
        "分類名",
        1,
        false,
        LocalDateTime.of(2026, 1, 1, 9, 0),
        LocalDateTime.of(2026, 1, 1, 9, 0));
  }

  private AssetCategoryDetail assetCategoryDetail(Long id, String code) {
    return new AssetCategoryDetail(
        id,
        code,
        "分類名",
        1,
        false,
        LocalDateTime.of(2026, 1, 1, 9, 0),
        LocalDateTime.of(2026, 1, 1, 9, 0));
  }
}
