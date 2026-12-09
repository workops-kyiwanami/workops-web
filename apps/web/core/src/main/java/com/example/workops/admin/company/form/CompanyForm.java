package com.example.workops.admin.company.form;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** PLATFORM_ADMINによる会社作成フォーム入力を保持する。 */
public record CompanyForm(
    @NotBlank(message = "会社コードを入力してください。") @Size(max = 50, message = "会社コードは50文字以内で入力してください。")
        String code,
    @NotBlank(message = "会社名を入力してください。") @Size(max = 100, message = "会社名は100文字以内で入力してください。")
        String name,
    @NotBlank(message = "ユーザー名を入力してください。")
        @Size(max = 100, message = "ユーザー名は100文字以内で入力してください。")
        String initialTenantManagerUsername,
    @NotBlank(message = "表示名を入力してください。")
        @Size(max = 100, message = "表示名は100文字以内で入力してください。")
        String initialTenantManagerName,
    @NotBlank(message = "メールアドレスを入力してください。")
        @Email(message = "メールアドレスは、メールアドレスの形式で入力してください。")
        @Size(max = 255, message = "メールアドレスは255文字以内で入力してください。")
        String initialTenantManagerEmail) {

  public static CompanyForm empty() {
    return new CompanyForm(null, null, null, null, null);
  }
}
