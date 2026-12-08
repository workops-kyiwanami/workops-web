package com.example.workops.common.web;

/**
 * ヘッダー（アプリの切替）と左パネル（アプリ内の画面）に出す項目。権限のある項目だけを true にする。
 *
 * <p>各項目の条件は、行き先の Controller の {@code @PreAuthorize} と同じにする。
 *
 * @param displayName ヘッダーの右端に出す表示名
 * @param requests 申請一覧
 * @param requestTypes 申請種別一覧
 * @param assets 資産一覧
 * @param assetIntakes 受け入れ待ち
 * @param assetCategories 資産分類一覧
 * @param companies 会社一覧（WorkOps管理者）
 * @param departments 部署一覧（テナント管理者。WorkOps管理者は会社詳細から開く）
 * @param platformUsers 全社のユーザー一覧（WorkOps管理者）
 * @param tenantUsers 自社のユーザー一覧（テナント管理者）
 * @param purchaseUrl 購買の URL。購買担当以上で、URL が設定されているときだけ値を持つ
 * @param pendingAssetIntakeCount 受け入れ待ちの件数。受け入れ待ちを出さないときは 0
 */
public record Navigation(
    String displayName,
    boolean requests,
    boolean requestTypes,
    boolean assets,
    boolean assetIntakes,
    boolean assetCategories,
    boolean companies,
    boolean departments,
    boolean platformUsers,
    boolean tenantUsers,
    String purchaseUrl,
    long pendingAssetIntakeCount) {

  /** 購買のアプリをヘッダーに出すか。 */
  public boolean purchaseApp() {
    return purchaseUrl != null;
  }

  /** 管理のアプリをヘッダーに出すか。 */
  public boolean adminApp() {
    return companies || departments || platformUsers || tenantUsers;
  }

  /** ヘッダーの「管理」の行き先。 */
  public String adminPath() {
    if (companies) {
      return "/admin/companies";
    }
    return "/users";
  }

  /** 左パネルの「ユーザー」の行き先。 */
  public String usersPath() {
    return platformUsers ? "/admin/users" : "/users";
  }
}
