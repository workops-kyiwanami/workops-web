package com.example.workops.admin.user.service;

import com.example.workops.admin.user.mapper.UserQueryMapper;
import com.example.workops.admin.user.model.UserCopy;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 他のアプリへ利用者の写しを渡すService。
 *
 * <p>workops-api から呼ばれるため、利用者の権限は検査しない（呼び出せるAPIはサービス間認証のスコープで決まる）。
 */
@Service
public class UserQueryService {

  private final UserQueryMapper userQueryMapper;

  public UserQueryService(UserQueryMapper userQueryMapper) {
    this.userQueryMapper = userQueryMapper;
  }

  /**
   * Cognito の sub から、会社に所属する利用者の写しを取得する。
   *
   * @param cognitoSub Cognito の sub
   * @return 利用者の写し。PLATFORM 利用者や削除済みの利用者は空
   */
  @Transactional(readOnly = true)
  public Optional<UserCopy> findByCognitoSub(String cognitoSub) {
    return userQueryMapper
        .findTenantUserByCognitoSub(cognitoSub)
        .map(
            row ->
                new UserCopy(
                    row.cognitoSub(),
                    row.companyId(),
                    row.name(),
                    row.email(),
                    userQueryMapper.findPermissionSetCodesByUserId(row.userId())));
  }
}
