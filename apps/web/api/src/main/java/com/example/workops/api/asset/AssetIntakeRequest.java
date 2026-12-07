package com.example.workops.api.asset;

import com.example.workops.asset.intake.model.AssetIntakeRegistration;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** 購買から届く資産の候補。 */
public record AssetIntakeRequest(
    @NotBlank @Size(max = 100) String itemName,
    @NotNull @Positive Integer quantity,
    @NotNull Long requestId,
    @NotNull Long purchaseOrderId,
    @NotNull Long receiptId) {

  AssetIntakeRegistration toRegistration() {
    return new AssetIntakeRegistration(itemName, quantity, requestId, purchaseOrderId, receiptId);
  }
}
