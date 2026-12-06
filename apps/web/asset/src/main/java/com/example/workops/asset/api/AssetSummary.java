package com.example.workops.asset.api;

/** 他モジュールへ公開する資産の要約。 */
public record AssetSummary(Long id, String code, String name, boolean deleted) {}
