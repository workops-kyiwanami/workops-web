package com.example.workops.asset.model;

/** 申請で選択・表示する資産。論理削除済みかどうかも持つ。 */
public record AssetOption(Long id, String code, String name, boolean deleted) {}
