package com.example.workops.admin.user.mapper;

import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 他のアプリへ渡す利用者の写しのSQLを実行するMapper。 */
@Mapper
public interface UserQueryMapper {

  Optional<UserCopyRow> findTenantUserByCognitoSub(@Param("cognitoSub") String cognitoSub);

  List<String> findPermissionSetCodesByUserId(@Param("userId") Long userId);

  /** 利用者の写しのうち、権限セットを除いた行。 */
  record UserCopyRow(Long userId, String cognitoSub, Long companyId, String name, String email) {}
}
