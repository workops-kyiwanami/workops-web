package com.example.workops.api.request;

import com.example.workops.asset.model.AssetOption;
import com.example.workops.request.purchase.model.PurchaseRequest;
import com.example.workops.request.purchase.model.PurchaseRequestDetail;
import java.time.LocalDateTime;

/** 購買へ返す申請の詳細。 */
public record PurchaseRequestResponse(
    Long id,
    String title,
    String content,
    String requesterName,
    String requestTypeName,
    LocalDateTime approvedAt,
    String purchaseStatusCode,
    RelatedAsset relatedAsset) {

  /** 関連資産。 */
  public record RelatedAsset(Long id, String code, String name) {}

  static PurchaseRequestResponse from(PurchaseRequest purchaseRequest) {
    PurchaseRequestDetail detail = purchaseRequest.detail();
    AssetOption asset = purchaseRequest.relatedAsset();
    return new PurchaseRequestResponse(
        detail.id(),
        detail.title(),
        detail.content(),
        detail.requesterName(),
        detail.requestTypeName(),
        detail.approvedAt(),
        detail.purchaseStatusCode(),
        asset == null ? null : new RelatedAsset(asset.id(), asset.code(), asset.name()));
  }
}
