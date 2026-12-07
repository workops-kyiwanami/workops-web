package com.example.workops.asset.intake.model;

/** 購買から受け取る資産の候補。 */
public record AssetIntakeRegistration(
    String itemName, Integer quantity, Long requestId, Long purchaseOrderId, Long receiptId) {}
