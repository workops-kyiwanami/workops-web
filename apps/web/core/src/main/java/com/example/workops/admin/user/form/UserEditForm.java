package com.example.workops.admin.user.form;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

/** 作成済みユーザーの編集可能項目を保持するフォーム。 */
public record UserEditForm(
    @NotBlank(message = "表示名を入力してください。") @Size(max = 100, message = "表示名は100文字以内で入力してください。")
        String name,
    @NotBlank(message = "メールアドレスを入力してください。")
        @Email(message = "メールアドレスの形式で入力してください。")
        @Size(max = 255, message = "メールアドレスは255文字以内で入力してください。")
        String email,
    Long departmentId,
    List<String> permissionSetCodes) {

  public UserEditForm {
    // 権限の表はアプリごとのラジオで送るため、「なし」の空文字と、送られなかった行の null を捨てる
    if (permissionSetCodes == null) {
      permissionSetCodes = List.of();
    } else {
      permissionSetCodes =
          List.copyOf(
              permissionSetCodes.stream().filter(code -> code != null && !code.isBlank()).toList());
    }
  }
}
