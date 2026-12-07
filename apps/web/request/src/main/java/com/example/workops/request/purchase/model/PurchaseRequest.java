package com.example.workops.request.purchase.model;

import com.example.workops.asset.model.AssetOption;

/** 購買へ返す申請。関連資産がなければ {@code relatedAsset} は null。 */
public record PurchaseRequest(PurchaseRequestDetail detail, AssetOption relatedAsset) {}
