package com.example.workops.request.purchase.model;

/** 購買へまだ送っていない承認。 */
public record RequestPurchaseOutboxItem(Long id, Long companyId, Long requestId) {}
