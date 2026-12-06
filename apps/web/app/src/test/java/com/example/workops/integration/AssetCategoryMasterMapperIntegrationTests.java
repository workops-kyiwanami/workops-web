package com.example.workops.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.workops.asset.category.form.AssetCategoryMasterSearchForm;
import com.example.workops.asset.category.mapper.AssetCategoryMasterMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** 資産分類Mapperの登録・更新・論理削除と会社境界を実DBで確認する。 */
class AssetCategoryMasterMapperIntegrationTests extends MapperIntegrationTestBase {

  @Autowired private AssetCategoryMasterMapper assetCategoryMasterMapper;

  @Test
  void assetCategoryMasterMapperHandlesCrudAndCompanyBoundary() {
    assetCategoryMasterMapper.insertAssetCategory(
        1L, "M8_ASSET_CATEGORY", "M8資産分類", 90, 3L, 3L);
    Long assetCategoryId = assetCategoryMasterMapper.findLastInsertId();

    assertThat(assetCategoryMasterMapper.existsCodeByCompanyId(1L, "M8_ASSET_CATEGORY")).isTrue();
    assertThat(assetCategoryMasterMapper.existsCodeByCompanyId(2L, "M8_ASSET_CATEGORY")).isFalse();
    assertThat(assetCategoryMasterMapper.findActiveByIdAndCompanyId(assetCategoryId, 1L))
        .isPresent();
    assertThat(assetCategoryMasterMapper.findActiveByIdAndCompanyId(assetCategoryId, 2L)).isEmpty();

    int otherCompanyDeleted =
        assetCategoryMasterMapper.logicalDeleteActiveByIdAndCompanyId(assetCategoryId, 2L, 3L);
    int deleted =
        assetCategoryMasterMapper.logicalDeleteActiveByIdAndCompanyId(assetCategoryId, 1L, 3L);

    assertThat(otherCompanyDeleted).isZero();
    assertThat(deleted).isEqualTo(1);
    assertThat(assetCategoryMasterMapper.findActiveByIdAndCompanyId(assetCategoryId, 1L)).isEmpty();
    assertThat(assetCategoryMasterMapper.findDeletedByIdAndCompanyId(assetCategoryId, 1L))
        .isPresent();
    assertThat(
            assetCategoryMasterMapper.findListByCompanyIdAndSearchForm(
                1L, new AssetCategoryMasterSearchForm(false)))
        .noneSatisfy(item -> assertThat(item.id()).isEqualTo(assetCategoryId));
    assertThat(
            assetCategoryMasterMapper.findListByCompanyIdAndSearchForm(
                1L, new AssetCategoryMasterSearchForm(true)))
        .anySatisfy(item -> assertThat(item.id()).isEqualTo(assetCategoryId));
    assertThat(assetCategoryMasterMapper.existsCodeByCompanyId(1L, "M8_ASSET_CATEGORY")).isTrue();

    assetCategoryMasterMapper.restoreDeletedByIdAndCompanyId(assetCategoryId, 1L, 3L);

    assertThat(assetCategoryMasterMapper.findActiveByIdAndCompanyId(assetCategoryId, 1L))
        .isPresent();
  }
}
