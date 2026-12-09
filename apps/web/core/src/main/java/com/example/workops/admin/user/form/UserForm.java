package com.example.workops.admin.user.form;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

/** ユーザー登録フォームの入力を保持する。区分と会社は、登録画面を開いた場所で決まる。 */
public record UserForm(
    @NotBlank(message = "利用者区分を選択してください。") String actorType,
    Long companyId,
    Long departmentId,
    @NotBlank(message = "ユーザー名を入力してください。") @Size(max = 100, message = "ユーザー名は100文字以内で入力してください。")
        String username,
    @NotBlank(message = "表示名を入力してください。") @Size(max = 100, message = "表示名は100文字以内で入力してください。")
        String name,
    @NotBlank(message = "メールアドレスを入力してください。")
        @Email(message = "メールアドレスの形式で入力してください。")
        @Size(max = 255, message = "メールアドレスは255文字以内で入力してください。")
        String email,
    List<String> permissionSetCodes) {

  public UserForm {
    // 権限の表はアプリごとのラジオで送るため、「なし」の空文字と、送られなかった行の null を捨てる
    if (permissionSetCodes == null) {
      permissionSetCodes = List.of();
    } else {
      permissionSetCodes =
          List.copyOf(
              permissionSetCodes.stream().filter(code -> code != null && !code.isBlank()).toList());
    }
  }

  /** 運営のユーザーの登録。区分は PLATFORM、権限は WorkOps管理者に決まる。 */
  public static UserForm forOperator() {
    return new UserForm(
        "PLATFORM", null, null, null, null, null, List.of("PLATFORM_ADMIN"));
  }

  /**
   * 会社のユーザーの登録。区分は TENANT に決まる。
   *
   * @param companyId WorkOps管理者が開いた会社。テナント管理者の自社登録では null
   */
  public static UserForm forCompany(Long companyId) {
    return new UserForm("TENANT", companyId, null, null, null, null, List.of());
  }
}
