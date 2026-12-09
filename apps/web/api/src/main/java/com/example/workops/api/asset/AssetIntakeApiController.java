package com.example.workops.api.asset;

import com.example.workops.asset.intake.service.AssetIntakeCommandService;
import com.example.workops.request.purchase.service.RequestPurchaseService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** 購買が検収した品物を、資産の候補として資産登録待ちに入れるAPI。 */
@RestController
public class AssetIntakeApiController {

  private final AssetIntakeCommandService assetIntakeCommandService;
  private final RequestPurchaseService requestPurchaseService;

  public AssetIntakeApiController(
      AssetIntakeCommandService assetIntakeCommandService,
      RequestPurchaseService requestPurchaseService) {
    this.assetIntakeCommandService = assetIntakeCommandService;
    this.requestPurchaseService = requestPurchaseService;
  }

  /** 作った候補のID。 */
  public record AssetIntakeResponse(Long id) {}

  @PostMapping("/api/companies/{companyId}/asset-intakes")
  @PreAuthorize("hasAuthority('SCOPE_workops-api/assets.intake')")
  @ResponseStatus(HttpStatus.CREATED)
  public AssetIntakeResponse register(
      @PathVariable Long companyId, @Valid @RequestBody AssetIntakeRequest body) {
    // The request must belong to the company in the path.
    if (requestPurchaseService.findPurchaseRequest(companyId, body.requestId()).isEmpty()) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "申請が見つかりません。");
    }
    return new AssetIntakeResponse(
        assetIntakeCommandService.register(companyId, body.toRegistration()));
  }
}
