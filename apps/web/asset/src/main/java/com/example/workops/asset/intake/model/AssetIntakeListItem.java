package com.example.workops.asset.intake.model;

import java.time.LocalDateTime;

/** 資産登録待ちの資産の候補。 */
public record AssetIntakeListItem(
    Long id,
    String itemName,
    Integer quantity,
    Long requestId,
    Long purchaseOrderId,
    Long receiptId,
    LocalDateTime createdAt) {}
