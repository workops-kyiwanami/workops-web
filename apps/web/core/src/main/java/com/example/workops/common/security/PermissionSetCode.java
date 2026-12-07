package com.example.workops.common.security;

import java.util.Collection;
import java.util.Set;

/**
 * WorkOpsで扱う権限セットコード。
 *
 * <p>申請と資産はアプリごとに VIEWER・EDITOR・MANAGER の3段階を持つ。購買は STAFF・MANAGER の2段階を持つ。
 * 部署とユーザーの管理は {@code TENANT_MANAGER}、
 * WorkOps全体の管理は {@code PLATFORM_ADMIN} が行う。
 */
public enum PermissionSetCode {
  PLATFORM_ADMIN,
  TENANT_MANAGER,
  REQUEST_VIEWER,
  REQUEST_EDITOR,
  REQUEST_MANAGER,
  ASSET_VIEWER,
  ASSET_EDITOR,
  ASSET_MANAGER,
  PURCHASE_STAFF,
  PURCHASE_MANAGER;

  private static final Set<String> PLATFORM_CODES = Set.of(PLATFORM_ADMIN.name());
  private static final Set<String> TENANT_CODES =
      Set.of(
          TENANT_MANAGER.name(),
          REQUEST_VIEWER.name(),
          REQUEST_EDITOR.name(),
          REQUEST_MANAGER.name(),
          ASSET_VIEWER.name(),
          ASSET_EDITOR.name(),
          ASSET_MANAGER.name(),
          PURCHASE_STAFF.name(),
          PURCHASE_MANAGER.name());

  /** PLATFORMユーザーへ割り当て可能な権限セットコードを返す。 */
  public static Set<String> platformCodes() {
    return PLATFORM_CODES;
  }

  /** TENANTユーザーへ割り当て可能な権限セットコードを返す。 */
  public static Set<String> tenantCodes() {
    return TENANT_CODES;
  }

  /** PLATFORMユーザー用の権限セットコードだけで構成されているか判定する。 */
  public static boolean isValidPlatformCodes(Collection<String> codes) {
    return PLATFORM_CODES.containsAll(codes);
  }

  /** TENANTユーザー用の権限セットコードだけで構成されているか判定する。 */
  public static boolean isValidTenantCodes(Collection<String> codes) {
    return TENANT_CODES.containsAll(codes);
  }
}
