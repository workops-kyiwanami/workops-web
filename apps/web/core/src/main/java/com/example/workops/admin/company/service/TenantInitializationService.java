package com.example.workops.admin.company.service;

import com.example.workops.admin.company.model.CompanyDataCount;
import java.util.List;

/**
 * 会社管理から業務モジュールを呼ぶためのインターフェース。
 *
 * <p>core は業務モジュールに依存しないため、会社作成時のマスタ初期値と会社管理に出す件数は、 業務モジュールがこのインターフェースを実装して提供する。
 */
public interface TenantInitializationService {

  /** 会社管理の画面に件数を並べる順番を返す。小さいほど先に表示する。 */
  int sortOrder();

  /**
   * 新しい会社に業務モジュールのマスタ初期値を入れる。会社作成と同じトランザクションで呼ばれる。
   *
   * @param companyId 初期化する会社ID
   * @param currentUserId 作成者・更新者として記録するユーザーID
   */
  void initializeTenant(Long companyId, Long currentUserId);

  /**
   * 会社に属する業務データの件数を返す。論理削除済みも含む。
   *
   * @param companyId 会社ID
   * @return 表示名と件数の一覧
   */
  List<CompanyDataCount> countByCompanyId(Long companyId);
}
