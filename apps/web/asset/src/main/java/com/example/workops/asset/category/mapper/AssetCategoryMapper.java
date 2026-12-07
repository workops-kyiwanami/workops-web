package com.example.workops.asset.category.mapper;

import com.example.workops.asset.category.form.AssetCategorySearchForm;
import com.example.workops.asset.category.model.AssetCategoryDetail;
import com.example.workops.asset.category.model.AssetCategoryListItem;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 資産分類マスタ管理のSQLを実行するMapper。 */
@Mapper
public interface AssetCategoryMapper {

  long countByCompanyId(@Param("companyId") Long companyId);

  Long findLastInsertId();

  List<AssetCategoryListItem> findListByCompanyIdAndSearchForm(
      @Param("companyId") Long companyId,
      @Param("assetCategorySearchForm")
          AssetCategorySearchForm assetCategorySearchForm);

  Optional<AssetCategoryDetail> findActiveByIdAndCompanyId(
      @Param("id") Long id, @Param("companyId") Long companyId);

  Optional<AssetCategoryDetail> findDeletedByIdAndCompanyId(
      @Param("id") Long id, @Param("companyId") Long companyId);

  boolean existsCodeByCompanyId(@Param("companyId") Long companyId, @Param("code") String code);

  int insertAssetCategory(
      @Param("companyId") Long companyId,
      @Param("code") String code,
      @Param("name") String name,
      @Param("sortOrder") Integer sortOrder,
      @Param("createdBy") Long createdBy,
      @Param("updatedBy") Long updatedBy);

  int updateActiveByIdAndCompanyId(
      @Param("id") Long id,
      @Param("companyId") Long companyId,
      @Param("name") String name,
      @Param("sortOrder") Integer sortOrder,
      @Param("updatedBy") Long updatedBy);

  int logicalDeleteActiveByIdAndCompanyId(
      @Param("id") Long id, @Param("companyId") Long companyId, @Param("updatedBy") Long updatedBy);

  int restoreDeletedByIdAndCompanyId(
      @Param("id") Long id, @Param("companyId") Long companyId, @Param("updatedBy") Long updatedBy);
}
