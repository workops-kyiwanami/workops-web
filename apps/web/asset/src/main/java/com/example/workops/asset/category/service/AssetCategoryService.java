package com.example.workops.asset.category.service;

import com.example.workops.asset.category.form.AssetCategoryForm;
import com.example.workops.asset.category.form.AssetCategorySearchForm;
import com.example.workops.asset.category.mapper.AssetCategoryMapper;
import com.example.workops.asset.category.model.AssetCategoryDetail;
import com.example.workops.asset.category.model.AssetCategoryListItem;
import com.example.workops.common.logging.OperationLogRecord;
import com.example.workops.common.logging.OperationLogger;
import com.example.workops.common.security.CurrentUserProvider;
import com.example.workops.common.security.LoginUserContext;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * 会社別の資産分類マスタ管理ユースケースを扱うService。
 *
 * <p>資産分類は {@code asset_categories} の会社別値として管理する。削除は物理削除ではなく {@code is_deleted = TRUE}
 * の論理削除であり、削除済みコードの再利用は許可しない。
 */
@Service
public class AssetCategoryService {

  private static final String GENERIC_MASTER_VALUE_TARGET_TYPE = "ASSET_CATEGORY";
  private static final String OPERATION_ASSET_CATEGORY_CREATE = "ASSET_CATEGORY_CREATE";
  private static final String OPERATION_ASSET_CATEGORY_UPDATE = "ASSET_CATEGORY_UPDATE";
  private static final String OPERATION_ASSET_CATEGORY_DELETE = "ASSET_CATEGORY_DELETE";
  private static final String OPERATION_ASSET_CATEGORY_RESTORE = "ASSET_CATEGORY_RESTORE";
  private static final String REASON_DUPLICATE_MASTER_VALUE_CODE = "DUPLICATE_MASTER_VALUE_CODE";
  private static final String REASON_MASTER_VALUE_NOT_FOUND_OR_FORBIDDEN =
      "MASTER_VALUE_NOT_FOUND_OR_FORBIDDEN";
  private static final String REASON_MASTER_VALUE_NOT_FOUND_OR_NOT_DELETED =
      "MASTER_VALUE_NOT_FOUND_OR_NOT_DELETED";
  private static final String EXCEPTION_RESPONSE_STATUS = "ResponseStatusException";

  private final CurrentUserProvider currentUserProvider;
  private final AssetCategoryMapper assetCategoryMapper;
  private final OperationLogger operationLogger;

  public AssetCategoryService(
      CurrentUserProvider currentUserProvider,
      AssetCategoryMapper assetCategoryMapper,
      OperationLogger operationLogger) {
    this.currentUserProvider = currentUserProvider;
    this.assetCategoryMapper = assetCategoryMapper;
    this.operationLogger = operationLogger;
  }

  /**
   * 現在ユーザーの会社に属する資産分類一覧を取得する。
   *
   * @param assetCategorySearchForm 削除済み表示条件を含む検索フォーム
   * @return 会社境界で絞り込まれた資産分類一覧
   */
  @Transactional(readOnly = true)
  @PreAuthorize("hasAuthority('ASSET_MANAGER')")
  public List<AssetCategoryListItem> findList(
      AssetCategorySearchForm assetCategorySearchForm) {
    LoginUserContext currentUser = currentUserProvider.requireCurrentUser();
    return assetCategoryMapper.findListByCompanyIdAndSearchForm(
        currentUser.companyId(), assetCategorySearchForm);
  }

  /**
   * 編集対象として未削除の資産分類を取得する。
   *
   * @param id 資産分類マスタ値ID
   * @return 編集対象の資産分類
   * @throws ResponseStatusException 対象が存在しない、他社値、または削除済みの場合
   */
  @Transactional(readOnly = true)
  @PreAuthorize("hasAuthority('ASSET_MANAGER')")
  public AssetCategoryDetail findForEdit(Long id) {
    LoginUserContext currentUser = currentUserProvider.requireCurrentUser();
    return assetCategoryMapper
        .findActiveByIdAndCompanyId(id, currentUser.companyId())
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "資産分類が見つかりません。"));
  }

  /**
   * 現在ユーザーの会社に資産分類を追加する。
   *
   * @param assetCategoryForm 入力済みの資産分類フォーム
   * @throws ResponseStatusException コードが同じ会社内で使用済みの場合
   */
  @Transactional
  @PreAuthorize("hasAuthority('ASSET_MANAGER')")
  public void create(AssetCategoryForm assetCategoryForm) {
    LoginUserContext currentUser = currentUserProvider.requireCurrentUser();
    assertUniqueCodeForCreate(currentUser, assetCategoryForm.code());

    assetCategoryMapper.insertAssetCategory(
        currentUser.companyId(),
        assetCategoryForm.code(),
        assetCategoryForm.name(),
        assetCategoryForm.sortOrder(),
        currentUser.userId(),
        currentUser.userId());
    Long createdId = assetCategoryMapper.findLastInsertId();
    logSuccess(currentUser, OPERATION_ASSET_CATEGORY_CREATE, createdId);
  }

  /**
   * 未削除の資産分類の名称と表示順を更新する。
   *
   * @param id 資産分類マスタ値ID
   * @param assetCategoryForm 更新後の資産分類フォーム
   * @throws ResponseStatusException 対象が存在しない、他社値、または削除済みの場合
   */
  @Transactional
  @PreAuthorize("hasAuthority('ASSET_MANAGER')")
  public void update(Long id, AssetCategoryForm assetCategoryForm) {
    LoginUserContext currentUser = currentUserProvider.requireCurrentUser();
    findActiveForOperation(id, currentUser, OPERATION_ASSET_CATEGORY_UPDATE);

    assetCategoryMapper.updateActiveByIdAndCompanyId(
        id,
        currentUser.companyId(),
        assetCategoryForm.name(),
        assetCategoryForm.sortOrder(),
        currentUser.userId());
    logSuccess(currentUser, OPERATION_ASSET_CATEGORY_UPDATE, id);
  }

  /**
   * 未削除の資産分類を論理削除する。
   *
   * @param id 資産分類マスタ値ID
   * @throws ResponseStatusException 対象が存在しない、他社値、または削除済みの場合
   */
  @Transactional
  @PreAuthorize("hasAuthority('ASSET_MANAGER')")
  public void delete(Long id) {
    LoginUserContext currentUser = currentUserProvider.requireCurrentUser();
    findActiveForOperation(id, currentUser, OPERATION_ASSET_CATEGORY_DELETE);

    assetCategoryMapper.logicalDeleteActiveByIdAndCompanyId(
        id, currentUser.companyId(), currentUser.userId());
    logSuccess(currentUser, OPERATION_ASSET_CATEGORY_DELETE, id);
  }

  /**
   * 削除済みの資産分類を復活させる。
   *
   * @param id 資産分類マスタ値ID
   * @throws ResponseStatusException 対象が存在しない、他社値、または未削除の場合
   */
  @Transactional
  @PreAuthorize("hasAuthority('ASSET_MANAGER')")
  public void restore(Long id) {
    LoginUserContext currentUser = currentUserProvider.requireCurrentUser();
    findDeletedForOperation(id, currentUser, OPERATION_ASSET_CATEGORY_RESTORE);

    assetCategoryMapper.restoreDeletedByIdAndCompanyId(
        id, currentUser.companyId(), currentUser.userId());
    logSuccess(currentUser, OPERATION_ASSET_CATEGORY_RESTORE, id);
  }

  /**
   * 資産分類作成時にコードが現在ユーザーの会社内で重複するか判定する。
   *
   * @param code 資産分類コード
   * @return 未削除・削除済みを問わず同じ会社内で使用済みの場合はtrue
   */
  @Transactional(readOnly = true)
  @PreAuthorize("hasAuthority('ASSET_MANAGER')")
  public boolean isDuplicateCodeForCreate(String code) {
    LoginUserContext currentUser = currentUserProvider.requireCurrentUser();
    return assetCategoryMapper.existsCodeByCompanyId(currentUser.companyId(), code);
  }


  private AssetCategoryDetail findActiveForOperation(
      Long id, LoginUserContext currentUser, String operation) {
    return assetCategoryMapper
        .findActiveByIdAndCompanyId(id, currentUser.companyId())
        .orElseThrow(
            () -> {
              logRejected(currentUser, operation, id, REASON_MASTER_VALUE_NOT_FOUND_OR_FORBIDDEN);
              return new ResponseStatusException(HttpStatus.NOT_FOUND, "資産分類が見つかりません。");
            });
  }

  private AssetCategoryDetail findDeletedForOperation(
      Long id, LoginUserContext currentUser, String operation) {
    return assetCategoryMapper
        .findDeletedByIdAndCompanyId(id, currentUser.companyId())
        .orElseThrow(
            () -> {
              logRejected(currentUser, operation, id, REASON_MASTER_VALUE_NOT_FOUND_OR_NOT_DELETED);
              return new ResponseStatusException(HttpStatus.NOT_FOUND, "資産分類が見つかりません。");
            });
  }

  private void assertUniqueCodeForCreate(LoginUserContext currentUser, String code) {
    if (assetCategoryMapper.existsCodeByCompanyId(currentUser.companyId(), code)) {
      logRejected(
          currentUser, OPERATION_ASSET_CATEGORY_CREATE, null, REASON_DUPLICATE_MASTER_VALUE_CODE);
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "資産分類コードは既に使用されています。");
    }
  }

  private void logSuccess(LoginUserContext currentUser, String operation, Long targetId) {
    operationLogger.logSuccess(
        new OperationLogRecord(
            currentUser, operation, GENERIC_MASTER_VALUE_TARGET_TYPE, targetId, null, false, null));
  }

  private void logRejected(
      LoginUserContext currentUser, String operation, Long targetId, String reasonCode) {
    operationLogger.logRejected(
        new OperationLogRecord(
            currentUser,
            operation,
            GENERIC_MASTER_VALUE_TARGET_TYPE,
            targetId,
            reasonCode,
            false,
            EXCEPTION_RESPONSE_STATUS));
  }
}
