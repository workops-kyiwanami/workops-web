package com.example.workops.common.web;

/**
 * ヘッダーと左パネルに出す件数を、業務モジュールから受け取るためのインターフェース。
 *
 * <p>core は業務モジュールに依存しないため、件数は業務モジュールがこのインターフェースを実装して提供する。
 */
public interface NavigationCountProvider {

  /**
   * 現在ユーザーの会社で、確定を待っている受け入れ待ちの件数を返す。資産編集者以上のときだけ呼ばれる。
   *
   * @return 受け入れ待ちの件数
   */
  long countPendingAssetIntakes();
}
