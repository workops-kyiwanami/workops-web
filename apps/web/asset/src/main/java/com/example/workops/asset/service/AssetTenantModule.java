package com.example.workops.asset.service;

import com.example.workops.admin.company.spi.BusinessDataCount;
import com.example.workops.admin.company.spi.TenantBusinessModule;
import com.example.workops.asset.category.mapper.AssetCategoryMasterMapper;
import com.example.workops.asset.mapper.AssetMapper;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** 会社管理に、資産モジュールのマスタ初期値と件数を提供する。 */
@Component
public class AssetTenantModule implements TenantBusinessModule {

  private static final int DISPLAY_ORDER = 20;

  private static final List<InitialAssetCategory> INITIAL_ASSET_CATEGORIES =
      List.of(
          new InitialAssetCategory("NOTE_PC", "ノートPC", 10),
          new InitialAssetCategory("DESKTOP_PC", "デスクトップPC", 20),
          new InitialAssetCategory("MONITOR", "モニター", 30),
          new InitialAssetCategory("TABLET", "タブレット", 40),
          new InitialAssetCategory("NETWORK_DEVICE", "ネットワーク機器", 50),
          new InitialAssetCategory("OTHER", "その他", 60));

  private final AssetMapper assetMapper;
  private final AssetCategoryMasterMapper assetCategoryMasterMapper;

  public AssetTenantModule(
      AssetMapper assetMapper, AssetCategoryMasterMapper assetCategoryMasterMapper) {
    this.assetMapper = assetMapper;
    this.assetCategoryMasterMapper = assetCategoryMasterMapper;
  }

  @Override
  public int displayOrder() {
    return DISPLAY_ORDER;
  }

  @Override
  @Transactional(propagation = Propagation.MANDATORY)
  public void initializeTenant(Long companyId, Long currentUserId) {
    for (InitialAssetCategory category : INITIAL_ASSET_CATEGORIES) {
      assetCategoryMasterMapper.insertAssetCategory(
          companyId,
          category.code(),
          category.name(),
          category.sortOrder(),
          currentUserId,
          currentUserId);
    }
  }

  @Override
  public List<BusinessDataCount> countByCompanyId(Long companyId) {
    return List.of(
        new BusinessDataCount("資産", assetMapper.countByCompanyId(companyId)),
        new BusinessDataCount("資産分類", assetCategoryMasterMapper.countByCompanyId(companyId)));
  }

  private record InitialAssetCategory(String code, String name, int sortOrder) {}
}
