package com.example.workops.request.type.model;

import java.time.LocalDateTime;

/** 申請種別マスタ編集操作で扱う申請種別の詳細。 */
public record RequestTypeDetail(
    Long id,
    String code,
    String name,
    Integer sortOrder,
    Boolean isPurchaseRequired,
    Boolean isDeleted,
    LocalDateTime createdAt,
    LocalDateTime updatedAt) {}
