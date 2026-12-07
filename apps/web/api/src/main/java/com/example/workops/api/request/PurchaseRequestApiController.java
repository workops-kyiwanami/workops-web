package com.example.workops.api.request;

import com.example.workops.request.purchase.service.RequestPurchaseService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** 購買が呼ぶ、申請の取得と購買状況の更新のAPI。 */
@RestController
public class PurchaseRequestApiController {

  private final RequestPurchaseService requestPurchaseService;

  public PurchaseRequestApiController(RequestPurchaseService requestPurchaseService) {
    this.requestPurchaseService = requestPurchaseService;
  }

  @GetMapping("/api/companies/{companyId}/requests/{requestId}")
  @PreAuthorize("hasAuthority('SCOPE_workops-api/requests.read')")
  public PurchaseRequestResponse find(@PathVariable Long companyId, @PathVariable Long requestId) {
    return requestPurchaseService
        .findPurchaseRequest(companyId, requestId)
        .map(PurchaseRequestResponse::from)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "申請が見つかりません。"));
  }

  @PutMapping("/api/companies/{companyId}/requests/{requestId}/purchase-status")
  @PreAuthorize("hasAuthority('SCOPE_workops-api/requests.purchase-status')")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void updatePurchaseStatus(
      @PathVariable Long companyId,
      @PathVariable Long requestId,
      @Valid @RequestBody PurchaseStatusRequest body) {
    requestPurchaseService.updatePurchaseStatus(companyId, requestId, body.purchaseStatusCode());
  }
}
