package com.example.workops.common.web;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/** ヘッダーと左パネルで使う設定を有効にする。 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(PurchaseWebProperties.class)
public class NavigationConfiguration {}
