package com.example.workops.asset.api;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/** 他モジュールが資産を参照するための公開インターフェース。 */
public interface AssetLookup {

  /**
   * 会社に属する未削除の資産を、選択肢として取得する。
   *
   * @param companyId 会社ID
   * @return 資産コード順の資産一覧
   */
  List<AssetSummary> findSelectableAssets(Long companyId);

  /**
   * 会社に属する未削除の資産か判定する。
   *
   * @param assetId 資産ID
   * @param companyId 会社ID
   * @return 選択できる資産ならtrue
   */
  boolean existsSelectableAsset(Long assetId, Long companyId);

  /**
   * 会社に属する資産を、論理削除済みも含めてID で取得する。
   *
   * @param companyId 会社ID
   * @param assetIds 資産IDの一覧
   * @return 資産IDをキーにした資産の要約
   */
  Map<Long, AssetSummary> findByIds(Long companyId, Collection<Long> assetIds);
}
