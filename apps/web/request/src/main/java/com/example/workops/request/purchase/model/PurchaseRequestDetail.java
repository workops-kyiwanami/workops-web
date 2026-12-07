package com.example.workops.request.purchase.model;

import java.time.LocalDateTime;

/** 購買が手配に使う申請の詳細。関連資産は asset モジュールから引いて足す。 */
public record PurchaseRequestDetail(
    Long id,
    Long companyId,
    String title,
    String content,
    String requesterName,
    String requestTypeName,
    LocalDateTime approvedAt,
    Long assetId,
    String purchaseStatusCode) {}
