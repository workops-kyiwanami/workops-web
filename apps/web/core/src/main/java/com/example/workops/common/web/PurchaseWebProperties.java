package com.example.workops.common.web;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * 購買の Web へのリンクに使う設定（{@code workops.purchase.*}）。
 *
 * @param webUrl 購買の Web の URL。空のときはヘッダーとトップに「購買」を出さない
 */
@ConfigurationProperties("workops.purchase")
public record PurchaseWebProperties(@DefaultValue("") String webUrl) {

  /** 購買の Web の URL が設定されているか。 */
  public boolean hasWebUrl() {
    return !webUrl.isBlank();
  }
}
