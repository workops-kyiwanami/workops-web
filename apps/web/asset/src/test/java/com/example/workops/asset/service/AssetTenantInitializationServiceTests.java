package com.example.workops.asset.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.workops.admin.company.model.CompanyDataCount;
import com.example.workops.asset.category.mapper.AssetCategoryMapper;
import com.example.workops.asset.mapper.AssetMapper;
import org.junit.jupiter.api.Test;

class AssetTenantInitializationServiceTests {

  private static final Long COMPANY_ID = 30L;
  private static final Long USER_ID = 7L;

  private final AssetMapper assetMapper = mock(AssetMapper.class);
  private final AssetCategoryMapper assetCategoryMapper =
      mock(AssetCategoryMapper.class);
  private final AssetTenantInitializationService assetTenantInitializationService =
      new AssetTenantInitializationService(assetMapper, assetCategoryMapper);

  @Test
  void initializeTenantInsertsSixAssetCategoriesForCompany() {
    assetTenantInitializationService.initializeTenant(COMPANY_ID, USER_ID);

    verify(assetCategoryMapper, times(6))
        .insertAssetCategory(eq(COMPANY_ID), anyString(), anyString(), anyInt(), eq(USER_ID), eq(USER_ID));
    verify(assetCategoryMapper)
        .insertAssetCategory(COMPANY_ID, "NOTE_PC", "ノートPC", 10, USER_ID, USER_ID);
  }

  @Test
  void countByCompanyIdReturnsAssetsThenAssetCategories() {
    when(assetMapper.countByCompanyId(COMPANY_ID)).thenReturn(3L);
    when(assetCategoryMapper.countByCompanyId(COMPANY_ID)).thenReturn(6L);

    assertThat(assetTenantInitializationService.countByCompanyId(COMPANY_ID))
        .containsExactly(new CompanyDataCount("資産", 3L), new CompanyDataCount("資産分類", 6L));
    assertThat(assetTenantInitializationService.sortOrder()).isEqualTo(20);
  }
}
