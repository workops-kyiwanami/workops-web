package com.example.workops.asset.form;

import jakarta.validation.constraints.NotBlank;

/** 資産の状態を変えるダイアログの入力を保持する。 */
public record AssetStatusForm(@NotBlank(message = "状態を選択してください。") String statusCode) {}
