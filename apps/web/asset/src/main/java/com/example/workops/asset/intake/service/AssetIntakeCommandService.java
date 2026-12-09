package com.example.workops.asset.intake.service;

import com.example.workops.asset.form.AssetForm;
import com.example.workops.asset.intake.form.AssetIntakeForm;
import com.example.workops.asset.intake.mapper.AssetIntakeMapper;
import com.example.workops.asset.intake.model.AssetIntakeListItem;
import com.example.workops.asset.intake.model.AssetIntakeRegistration;
import com.example.workops.asset.service.AssetCommandService;
import com.example.workops.common.security.CurrentUserProvider;
import com.example.workops.common.security.LoginUserContext;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * 購買から受け取った資産の候補を、資産登録待ちとして扱うService。
 *
 * <p>{@link #register} は workops-api から呼ばれるため、会社IDを引数で受け取り、利用者の権限は検査しない。確定は資産編集者以上が行い、
 * 資産の登録は {@link AssetCommandService#createAsset} に任せる。
 */
@Service
public class AssetIntakeCommandService {

  private static final String INTAKE_ASSET_STATUS_CODE = "AVAILABLE";

  private final CurrentUserProvider currentUserProvider;
  private final AssetIntakeMapper assetIntakeMapper;
  private final AssetCommandService assetCommandService;

  public AssetIntakeCommandService(
      CurrentUserProvider currentUserProvider,
      AssetIntakeMapper assetIntakeMapper,
      AssetCommandService assetCommandService) {
    this.currentUserProvider = currentUserProvider;
    this.assetIntakeMapper = assetIntakeMapper;
    this.assetCommandService = assetCommandService;
  }

  /**
   * 資産の候補を資産登録待ちに入れる。同じ入荷IDの候補がすでにあれば、その候補を返す。
   *
   * @param companyId 会社ID
   * @param registration 資産の候補
   * @return 資産登録待ちの候補ID
   */
  @Transactional
  public Long register(Long companyId, AssetIntakeRegistration registration) {
    return assetIntakeMapper
        .findIdByCompanyIdAndReceiptId(companyId, registration.receiptId())
        .orElseGet(
            () -> {
              assetIntakeMapper.insertPending(companyId, registration);
              return assetIntakeMapper.findLastInsertId();
            });
  }

  /**
   * 現在ユーザーの会社の資産登録待ちを取得する。
   *
   * @return 資産登録待ちの候補
   */
  @Transactional(readOnly = true)
  @PreAuthorize("hasAnyAuthority('ASSET_EDITOR','ASSET_MANAGER')")
  public List<AssetIntakeListItem> findPendingList() {
    return assetIntakeMapper.findPendingListByCompanyId(
        currentUserProvider.requireCurrentUser().companyId());
  }

  /**
   * 現在ユーザーの会社の資産登録待ちの件数を数える。
   *
   * @return 資産登録待ちの件数
   */
  @Transactional(readOnly = true)
  @PreAuthorize("hasAnyAuthority('ASSET_EDITOR','ASSET_MANAGER')")
  public long countPending() {
    return assetIntakeMapper.countPendingByCompanyId(
        currentUserProvider.requireCurrentUser().companyId());
  }

  /**
   * 現在ユーザーの会社の資産登録待ちを1件取得する。
   *
   * @param id 候補ID
   * @return 資産登録待ちの候補
   * @throws ResponseStatusException 候補がない、または確定済みの場合
   */
  @Transactional(readOnly = true)
  @PreAuthorize("hasAnyAuthority('ASSET_EDITOR','ASSET_MANAGER')")
  public AssetIntakeListItem findPending(Long id) {
    return assetIntakeMapper
        .findPendingByIdAndCompanyId(id, currentUserProvider.requireCurrentUser().companyId())
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "資産登録待ちの品物が見つかりません。"));
  }

  /**
   * 資産の候補を確定し、資産を1件登録する。品名を資産名にし、数量と購買の番号を備考に書く。
   *
   * @param id 候補ID
   * @param assetIntakeForm 資産コード・資産分類・部署
   * @return 登録した資産ID
   */
  @Transactional
  @PreAuthorize("hasAnyAuthority('ASSET_EDITOR','ASSET_MANAGER')")
  public Long confirm(Long id, AssetIntakeForm assetIntakeForm) {
    LoginUserContext currentUser = currentUserProvider.requireCurrentUser();
    AssetIntakeListItem intake = findPending(id);
    String note =
        "数量 %d（申請 %d、発注 %d、入荷 %d）"
            .formatted(
                intake.quantity(), intake.requestId(), intake.purchaseOrderId(), intake.receiptId());
    Long assetId =
        assetCommandService.createAsset(
            new AssetForm(
                assetIntakeForm.code(),
                intake.itemName(),
                assetIntakeForm.assetCategoryId(),
                assetIntakeForm.departmentId(),
                INTAKE_ASSET_STATUS_CODE,
                note));
    assetIntakeMapper.confirmPendingByIdAndCompanyId(
        id, currentUser.companyId(), assetId, currentUser.userId());
    return assetId;
  }
}
