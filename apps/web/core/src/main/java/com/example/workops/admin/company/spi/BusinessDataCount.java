package com.example.workops.admin.company.spi;

import java.util.List;
import java.util.stream.Collectors;

/** 会社管理の画面に出す業務データの表示名と件数。 */
public record BusinessDataCount(String label, long count) {

  /**
   * 件数を「申請 2 件、資産 3 件」の形の文に並べる。
   *
   * @param counts 件数の一覧
   * @return 読点でつないだ文
   */
  public static String summary(List<BusinessDataCount> counts) {
    return counts.stream()
        .map(count -> count.label() + " " + count.count() + " 件")
        .collect(Collectors.joining("、"));
  }
}
