package com.example.workops.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.workops.asset.category.form.AssetCategorySearchForm;
import com.example.workops.asset.category.mapper.AssetCategoryMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** 資産分類Mapperの登録・更新・論理削除と会社境界を実DBで確認する。 */
class AssetCategoryMapperIntegrationTests extends MapperIntegrationTestBase {

  @Autowired private AssetCategoryMapper assetCategoryMapper;

  @Test
  void assetCategoryMapperHandlesCrudAndCompanyBoundary() {
    assetCategoryMapper.insertAssetCategory(
        1L, "M8_ASSET_CATEGORY", "M8資産分類", 90, 3L, 3L);
    Long assetCategoryId = assetCategoryMapper.findLastInsertId();

    assertThat(assetCategoryMapper.existsCodeByCompanyId(1L, "M8_ASSET_CATEGORY")).isTrue();
    assertThat(assetCategoryMapper.existsCodeByCompanyId(2L, "M8_ASSET_CATEGORY")).isFalse();
    assertThat(assetCategoryMapper.findActiveByIdAndCompanyId(assetCategoryId, 1L))
        .isPresent();
    assertThat(assetCategoryMapper.findActiveByIdAndCompanyId(assetCategoryId, 2L)).isEmpty();

    int otherCompanyDeleted =
        assetCategoryMapper.logicalDeleteActiveByIdAndCompanyId(assetCategoryId, 2L, 3L);
    int deleted =
        assetCategoryMapper.logicalDeleteActiveByIdAndCompanyId(assetCategoryId, 1L, 3L);

    assertThat(otherCompanyDeleted).isZero();
    assertThat(deleted).isEqualTo(1);
    assertThat(assetCategoryMapper.findActiveByIdAndCompanyId(assetCategoryId, 1L)).isEmpty();
    assertThat(assetCategoryMapper.findDeletedByIdAndCompanyId(assetCategoryId, 1L))
        .isPresent();
    assertThat(
            assetCategoryMapper.findListByCompanyIdAndSearchForm(
                1L, new AssetCategorySearchForm(false)))
        .noneSatisfy(item -> assertThat(item.id()).isEqualTo(assetCategoryId));
    assertThat(
            assetCategoryMapper.findListByCompanyIdAndSearchForm(
                1L, new AssetCategorySearchForm(true)))
        .anySatisfy(item -> assertThat(item.id()).isEqualTo(assetCategoryId));
    assertThat(assetCategoryMapper.existsCodeByCompanyId(1L, "M8_ASSET_CATEGORY")).isTrue();

    assetCategoryMapper.restoreDeletedByIdAndCompanyId(assetCategoryId, 1L, 3L);

    assertThat(assetCategoryMapper.findActiveByIdAndCompanyId(assetCategoryId, 1L))
        .isPresent();
  }
}
