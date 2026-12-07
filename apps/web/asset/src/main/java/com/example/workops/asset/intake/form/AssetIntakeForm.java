package com.example.workops.asset.intake.form;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** 資産の候補を確定するときに入れる、資産コード・資産分類・部署。 */
public record AssetIntakeForm(
    @NotBlank(message = "資産コードを入力してください。") @Size(max = 50, message = "資産コードは50文字以内で入力してください。")
        String code,
    @NotNull(message = "資産カテゴリを選択してください。") Long assetCategoryId,
    Long departmentId) {

  public static AssetIntakeForm empty() {
    return new AssetIntakeForm(null, null, null);
  }
}
