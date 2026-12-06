package com.example.workops.asset.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.example.workops.asset.api.AssetSummary;
import com.example.workops.asset.mapper.AssetMapper;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AssetLookupServiceTests {

  private static final Long COMPANY_ID = 1L;

  private final AssetMapper assetMapper = mock(AssetMapper.class);
  private final AssetLookupService assetLookupService = new AssetLookupService(assetMapper);

  @Test
  void selectableAssetsAndExistenceUseCompanyId() {
    AssetSummary asset = new AssetSummary(10L, "KTHM-NB-001", "営業部ノートPC", false);
    when(assetMapper.findSelectableSummariesByCompanyId(COMPANY_ID)).thenReturn(List.of(asset));
    when(assetMapper.existsSelectableAssetByIdAndCompanyId(10L, COMPANY_ID)).thenReturn(true);

    assertThat(assetLookupService.findSelectableAssets(COMPANY_ID)).containsExactly(asset);
    assertThat(assetLookupService.existsSelectableAsset(10L, COMPANY_ID)).isTrue();
  }

  @Test
  void findByIdsSkipsNullAndDuplicateIdsAndKeysByAssetId() {
    AssetSummary asset = new AssetSummary(10L, "KTHM-NB-001", "営業部ノートPC", true);
    when(assetMapper.findSummariesByIdsAndCompanyId(COMPANY_ID, List.of(10L)))
        .thenReturn(List.of(asset));

    Map<Long, AssetSummary> assets =
        assetLookupService.findByIds(COMPANY_ID, Arrays.asList(10L, null, 10L));

    assertThat(assets).containsExactly(Map.entry(10L, asset));
    verify(assetMapper).findSummariesByIdsAndCompanyId(COMPANY_ID, List.of(10L));
  }

  @Test
  void findByIdsWithoutIdsReturnsEmptyMapThatAcceptsNullLookup() {
    Map<Long, AssetSummary> assets = assetLookupService.findByIds(COMPANY_ID, Arrays.asList(null, null));

    assertThat(assets).isEmpty();
    assertThat(assets.get(null)).isNull();
    verifyNoInteractions(assetMapper);
  }
}
