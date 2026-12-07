package com.example.workops.admin.user.model;

import java.util.List;

/** 他のアプリが持つ利用者の写し。会社に所属する TENANT 利用者だけを返す。 */
public record UserCopy(
    String cognitoSub,
    Long companyId,
    String name,
    String email,
    List<String> permissionSetCodes) {

  public UserCopy {
    permissionSetCodes = List.copyOf(permissionSetCodes);
  }
}
