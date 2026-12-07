package com.example.workops.request.purchase.service;

import com.example.workops.asset.model.AssetOption;
import com.example.workops.asset.service.AssetQueryService;
import com.example.workops.request.purchase.mapper.RequestPurchaseMapper;
import com.example.workops.request.purchase.model.PurchaseRequest;
import com.example.workops.request.purchase.model.PurchaseRequestDetail;
import java.util.List;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * 申請の購買状況を扱うService。
 *
 * <p>承認時の記録は申請の承認と同じトランザクションで行う。購買からの取得と更新は workops-api から呼ばれるため、会社IDを引数で受け取り、
 * 利用者の権限は検査しない（呼び出せるAPIはサービス間認証のスコープで決まる）。
 */
@Service
public class RequestPurchaseService {

  private final RequestPurchaseMapper requestPurchaseMapper;
  private final AssetQueryService assetQueryService;

  public RequestPurchaseService(
      RequestPurchaseMapper requestPurchaseMapper, AssetQueryService assetQueryService) {
    this.requestPurchaseMapper = requestPurchaseMapper;
    this.assetQueryService = assetQueryService;
  }

  /**
   * 承認した申請が購買手配ありなら、購買状況を手配待ちにし、購買への送信待ちに書く。
   *
   * @param requestId 承認した申請ID
   * @param requestTypeId 申請種別ID
   * @param companyId 会社ID
   */
  @Transactional(propagation = Propagation.MANDATORY)
  public void recordApproval(Long requestId, Long requestTypeId, Long companyId) {
    if (!requestPurchaseMapper.existsPurchaseRequiredRequestType(requestTypeId, companyId)) {
      return;
    }
    requestPurchaseMapper.markAwaitingArrangementByIdAndCompanyId(requestId, companyId);
    requestPurchaseMapper.insertOutbox(companyId, requestId);
  }

  /**
   * 購買状況を持つ申請を取得する。
   *
   * @param companyId 会社ID
   * @param requestId 申請ID
   * @return 申請。他社の申請や購買状況のない申請は空
   */
  @Transactional(readOnly = true)
  public Optional<PurchaseRequest> findPurchaseRequest(Long companyId, Long requestId) {
    return requestPurchaseMapper
        .findPurchaseRequestByIdAndCompanyId(requestId, companyId)
        .map(detail -> new PurchaseRequest(detail, findRelatedAsset(detail)));
  }

  /**
   * 申請の購買状況を更新する。
   *
   * @param companyId 会社ID
   * @param requestId 申請ID
   * @param purchaseStatusCode 購買状況コード
   * @throws ResponseStatusException コードが不正なら400、申請がない・購買状況を持たないなら404
   */
  @Transactional
  public void updatePurchaseStatus(Long companyId, Long requestId, String purchaseStatusCode) {
    if (purchaseStatusCode == null
        || !requestPurchaseMapper.existsPurchaseStatusCode(purchaseStatusCode)) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "購買状況が正しくありません。");
    }
    int updated =
        requestPurchaseMapper.updatePurchaseStatusByIdAndCompanyId(
            requestId, companyId, purchaseStatusCode);
    if (updated == 0) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "申請が見つかりません。");
    }
  }

  private AssetOption findRelatedAsset(PurchaseRequestDetail detail) {
    if (detail.assetId() == null) {
      return null;
    }
    return assetQueryService
        .findAssetOptionsByIds(detail.companyId(), List.of(detail.assetId()))
        .get(detail.assetId());
  }
}
