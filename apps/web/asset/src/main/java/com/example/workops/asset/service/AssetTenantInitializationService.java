package com.example.workops.asset.service;

import com.example.workops.admin.company.model.CompanyDataCount;
import com.example.workops.admin.company.service.TenantInitializationService;
import com.example.workops.asset.category.mapper.AssetCategoryMapper;
import com.example.workops.asset.mapper.AssetMapper;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** 会社管理に、資産モジュールのマスタ初期値と件数を提供する。 */
@Service
public class AssetTenantInitializationService implements TenantInitializationService {

  private static final int SORT_ORDER = 20;

  private static final List<InitialAssetCategory> INITIAL_ASSET_CATEGORIES =
      List.of(
          new InitialAssetCategory("NOTE_PC", "ノートPC", 10),
          new InitialAssetCategory("DESKTOP_PC", "デスクトップPC", 20),
          new InitialAssetCategory("MONITOR", "モニター", 30),
          new InitialAssetCategory("TABLET", "タブレット", 40),
          new InitialAssetCategory("NETWORK_DEVICE", "ネットワーク機器", 50),
          new InitialAssetCategory("OTHER", "その他", 60));

  private final AssetMapper assetMapper;
  private final AssetCategoryMapper assetCategoryMapper;

  public AssetTenantInitializationService(
      AssetMapper assetMapper, AssetCategoryMapper assetCategoryMapper) {
    this.assetMapper = assetMapper;
    this.assetCategoryMapper = assetCategoryMapper;
  }

  @Override
  public int sortOrder() {
    return SORT_ORDER;
  }

  @Override
  @Transactional(propagation = Propagation.MANDATORY)
  public void initializeTenant(Long companyId, Long currentUserId) {
    for (InitialAssetCategory category : INITIAL_ASSET_CATEGORIES) {
      assetCategoryMapper.insertAssetCategory(
          companyId,
          category.code(),
          category.name(),
          category.sortOrder(),
          currentUserId,
          currentUserId);
    }
  }

  @Override
  public List<CompanyDataCount> countByCompanyId(Long companyId) {
    return List.of(
        new CompanyDataCount("資産", assetMapper.countByCompanyId(companyId)),
        new CompanyDataCount("資産分類", assetCategoryMapper.countByCompanyId(companyId)));
  }

  private record InitialAssetCategory(String code, String name, int sortOrder) {}
}
