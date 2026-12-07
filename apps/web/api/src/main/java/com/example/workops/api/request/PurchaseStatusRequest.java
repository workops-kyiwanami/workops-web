package com.example.workops.api.request;

import jakarta.validation.constraints.NotBlank;

/** 購買状況の更新内容。 */
public record PurchaseStatusRequest(@NotBlank String purchaseStatusCode) {}
