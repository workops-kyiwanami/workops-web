package com.example.workops.request.type.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.workops.request.type.form.RequestTypeForm;
import com.example.workops.request.type.form.RequestTypeSearchForm;
import com.example.workops.request.type.model.RequestTypeDetail;
import com.example.workops.request.type.model.RequestTypeListItem;
import com.example.workops.request.type.service.RequestTypeService;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

class RequestTypeControllerTests {

  private final RequestTypeService requestTypeService =
      mock(RequestTypeService.class);
  private final RequestTypeController controller =
      new RequestTypeController(requestTypeService);

  @Test
  void listShowsRequestTypes() {
    RequestTypeSearchForm searchForm = new RequestTypeSearchForm(false);
    when(requestTypeService.findList(searchForm))
        .thenReturn(List.of(requestTypeListItem(1L, "REQ01")));
    ExtendedModelMap model = new ExtendedModelMap();

    String view = controller.list(searchForm, model);

    assertThat(view).isEqualTo("request/type/request-type-list");
    assertThat(model.asMap())
        .containsEntry("requestTypes", List.of(requestTypeListItem(1L, "REQ01")))
        .containsEntry("requestTypeForm", RequestTypeForm.empty())
        .containsEntry("dialogMode", null)
        .containsEntry("requestTypeId", null);
  }

  @Test
  void createShowsListWithCreateDialogWhenValidationErrors() {
    RequestTypeForm form = new RequestTypeForm("REQ01", "備品購入", 1, false);
    BindingResult bindingResult = new BeanPropertyBindingResult(form, "requestTypeForm");
    bindingResult.rejectValue("code", "required", "入力必須");
    RequestTypeSearchForm searchForm = new RequestTypeSearchForm(false);
    when(requestTypeService.findList(searchForm))
        .thenReturn(List.of(requestTypeListItem(1L, "REQ01")));
    ExtendedModelMap model = new ExtendedModelMap();

    String view = controller.create(form, bindingResult, model, new RedirectAttributesModelMap());

    assertThat(view).isEqualTo("request/type/request-type-list");
    assertThat(bindingResult.hasErrors()).isTrue();
    assertThat(model.asMap())
        .containsEntry("requestTypes", List.of(requestTypeListItem(1L, "REQ01")))
        .containsEntry("requestTypeSearchForm", searchForm)
        .containsEntry("requestTypeForm", form)
        .containsEntry("dialogMode", "create")
        .containsEntry("requestTypeId", null);
    verify(requestTypeService, never()).isDuplicateCodeForCreate(form.code());
    verify(requestTypeService, never()).create(form);
  }

  @Test
  void createRejectsDuplicateCode() {
    RequestTypeForm form = new RequestTypeForm("REQ01", "備品購入", 1, false);
    BindingResult bindingResult = new BeanPropertyBindingResult(form, "requestTypeForm");
    when(requestTypeService.isDuplicateCodeForCreate(form.code())).thenReturn(true);

    ExtendedModelMap model = new ExtendedModelMap();

    String view = controller.create(form, bindingResult, model, new RedirectAttributesModelMap());

    assertThat(view).isEqualTo("request/type/request-type-list");
    assertThat(model.asMap()).containsEntry("dialogMode", "create");
    verify(requestTypeService, never()).create(form);
    assertThat(bindingResult.getFieldError("code")).isNotNull();
    assertThat(bindingResult.getFieldError("code").getCode()).isEqualTo("duplicate");
    assertThat(bindingResult.getFieldError("code").getDefaultMessage())
        .isEqualTo("申請種別コードは既に使用されています。");
  }

  @Test
  void createRejectsDuplicateCodeAsErrorResponse() {
    RequestTypeForm form = new RequestTypeForm("REQ01", "備品購入", 1, false);
    BindingResult bindingResult = new BeanPropertyBindingResult(form, "requestTypeForm");
    when(requestTypeService.isDuplicateCodeForCreate(form.code())).thenReturn(true);

    ExtendedModelMap model = new ExtendedModelMap();

    String view = controller.create(form, bindingResult, model, new RedirectAttributesModelMap());

    assertThat(view).isEqualTo("request/type/request-type-list");
    assertThat(model.asMap()).containsEntry("dialogMode", "create");
    verify(requestTypeService, never()).create(form);
    assertThat(bindingResult.getFieldError("code")).isNotNull();
  }

  @Test
  void createRedirectsAfterSuccess() {
    RequestTypeForm form = new RequestTypeForm("REQ01", "備品購入", 1, false);
    RedirectAttributes redirectAttributes = new RedirectAttributesModelMap();

    String view =
        controller.create(
            form,
            new BeanPropertyBindingResult(form, "requestTypeForm"),
            new ExtendedModelMap(),
            redirectAttributes);

    assertThat(view).isEqualTo("redirect:/masters/request-types");
    assertThat(new java.util.HashMap<String, Object>(redirectAttributes.getFlashAttributes()))
        .containsEntry("message", "申請種別を登録しました。");
  }

  @Test
  void updateShowsListWithEditDialogWhenValidationErrors() {
    RequestTypeForm form = new RequestTypeForm("REQ01", "備品購入", 1, false);
    BindingResult bindingResult = new BeanPropertyBindingResult(form, "requestTypeForm");
    bindingResult.rejectValue("name", "required", "入力必須");
    when(requestTypeService.findForEdit(1L)).thenReturn(requestTypeDetail(1L, "REQ01"));

    ExtendedModelMap model = new ExtendedModelMap();

    String view =
        controller.update(1L, form, bindingResult, model, new RedirectAttributesModelMap());

    assertThat(view).isEqualTo("request/type/request-type-list");
    assertThat(bindingResult.hasErrors()).isTrue();
    assertThat(model.asMap())
        .containsEntry("requestTypeSearchForm", new RequestTypeSearchForm(false))
        .containsEntry("requestTypeForm", form)
        .containsEntry("dialogMode", "edit")
        .containsEntry("requestTypeId", 1L);
    verify(requestTypeService).findForEdit(1L);
    verify(requestTypeService, never()).update(1L, form);
  }

  @Test
  void updateRedirectsAfterSuccess() {
    RequestTypeForm form = new RequestTypeForm("REQ01", "備品購入", 1, false);
    BindingResult bindingResult = new BeanPropertyBindingResult(form, "requestTypeForm");
    when(requestTypeService.findForEdit(1L)).thenReturn(requestTypeDetail(1L, "REQ01"));
    RedirectAttributes redirectAttributes = new RedirectAttributesModelMap();

    String view =
        controller.update(1L, form, bindingResult, new ExtendedModelMap(), redirectAttributes);

    assertThat(view).isEqualTo("redirect:/masters/request-types");
    assertThat(new java.util.HashMap<String, Object>(redirectAttributes.getFlashAttributes()))
        .containsEntry("message", "申請種別を保存しました。");
  }

  @Test
  void deleteRedirectsAfterSuccess() {
    RedirectAttributes redirectAttributes = new RedirectAttributesModelMap();

    String view = controller.delete(1L, redirectAttributes);

    assertThat(view).isEqualTo("redirect:/masters/request-types");
    assertThat(new java.util.HashMap<String, Object>(redirectAttributes.getFlashAttributes()))
        .containsEntry("message", "申請種別を削除しました。");
  }

  @Test
  void restoreRedirectsAfterSuccess() {
    RedirectAttributes redirectAttributes = new RedirectAttributesModelMap();

    String view = controller.restore(1L, redirectAttributes);

    assertThat(view).isEqualTo("redirect:/masters/request-types");
    assertThat(new java.util.HashMap<String, Object>(redirectAttributes.getFlashAttributes()))
        .containsEntry("message", "申請種別を復活しました。");
  }

  private RequestTypeListItem requestTypeListItem(Long id, String code) {
    return new RequestTypeListItem(
        id,
        code,
        "申請種別",
        1,
        false,
        false,
        LocalDateTime.of(2026, 1, 1, 9, 0),
        LocalDateTime.of(2026, 1, 1, 9, 0));
  }

  private RequestTypeDetail requestTypeDetail(Long id, String code) {
    return new RequestTypeDetail(
        id,
        code,
        "申請種別",
        1,
        false,
        false,
        LocalDateTime.of(2026, 1, 1, 9, 0),
        LocalDateTime.of(2026, 1, 1, 9, 0));
  }
}
