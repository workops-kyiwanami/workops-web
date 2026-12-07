package com.example.workops.request.type.form;

import com.example.workops.request.type.model.RequestTypeDetail;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** 申請種別マスタの登録・編集フォーム入力を保持する。 */
public record RequestTypeForm(
    @NotBlank(message = "申請種別コードを入力してください。") @Size(max = 50, message = "申請種別コードは50文字以内で入力してください。")
        String code,
    @NotBlank(message = "申請種別名を入力してください。") @Size(max = 100, message = "申請種別名は100文字以内で入力してください。")
        String name,
    @NotNull(message = "表示順を入力してください。") Integer sortOrder,
    boolean purchaseRequired) {

  public static RequestTypeForm empty() {
    return new RequestTypeForm(null, null, null, false);
  }

  public static RequestTypeForm from(RequestTypeDetail requestTypeDetail) {
    return new RequestTypeForm(
        requestTypeDetail.code(),
        requestTypeDetail.name(),
        requestTypeDetail.sortOrder(),
        Boolean.TRUE.equals(requestTypeDetail.isPurchaseRequired()));
  }
}
