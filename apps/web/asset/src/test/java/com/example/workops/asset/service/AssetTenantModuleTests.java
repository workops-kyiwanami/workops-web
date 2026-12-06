package com.example.workops.asset.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.workops.admin.company.spi.BusinessDataCount;
import com.example.workops.asset.category.mapper.AssetCategoryMasterMapper;
import com.example.workops.asset.mapper.AssetMapper;
import org.junit.jupiter.api.Test;

class AssetTenantModuleTests {

  private static final Long COMPANY_ID = 30L;
  private static final Long USER_ID = 7L;

  private final AssetMapper assetMapper = mock(AssetMapper.class);
  private final AssetCategoryMasterMapper assetCategoryMasterMapper =
      mock(AssetCategoryMasterMapper.class);
  private final AssetTenantModule assetTenantModule =
      new AssetTenantModule(assetMapper, assetCategoryMasterMapper);

  @Test
  void initializeTenantInsertsSixAssetCategoriesForCompany() {
    assetTenantModule.initializeTenant(COMPANY_ID, USER_ID);

    verify(assetCategoryMasterMapper, times(6))
        .insertAssetCategory(eq(COMPANY_ID), anyString(), anyString(), anyInt(), eq(USER_ID), eq(USER_ID));
    verify(assetCategoryMasterMapper)
        .insertAssetCategory(COMPANY_ID, "NOTE_PC", "ノートPC", 10, USER_ID, USER_ID);
  }

  @Test
  void countByCompanyIdReturnsAssetsThenAssetCategories() {
    when(assetMapper.countByCompanyId(COMPANY_ID)).thenReturn(3L);
    when(assetCategoryMasterMapper.countByCompanyId(COMPANY_ID)).thenReturn(6L);

    assertThat(assetTenantModule.countByCompanyId(COMPANY_ID))
        .containsExactly(new BusinessDataCount("資産", 3L), new BusinessDataCount("資産分類", 6L));
    assertThat(assetTenantModule.displayOrder()).isEqualTo(20);
  }
}
