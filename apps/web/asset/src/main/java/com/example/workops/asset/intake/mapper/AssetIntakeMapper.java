package com.example.workops.asset.intake.mapper;

import com.example.workops.asset.intake.model.AssetIntakeListItem;
import com.example.workops.asset.intake.model.AssetIntakeRegistration;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 資産登録待ちの資産の候補のSQLを実行するMapper。 */
@Mapper
public interface AssetIntakeMapper {

  List<AssetIntakeListItem> findPendingListByCompanyId(@Param("companyId") Long companyId);

  long countPendingByCompanyId(@Param("companyId") Long companyId);

  Optional<AssetIntakeListItem> findPendingByIdAndCompanyId(
      @Param("id") Long id, @Param("companyId") Long companyId);

  Optional<Long> findIdByCompanyIdAndReceiptId(
      @Param("companyId") Long companyId, @Param("receiptId") Long receiptId);

  int insertPending(
      @Param("companyId") Long companyId,
      @Param("registration") AssetIntakeRegistration registration);

  Long findLastInsertId();

  int confirmPendingByIdAndCompanyId(
      @Param("id") Long id,
      @Param("companyId") Long companyId,
      @Param("assetId") Long assetId,
      @Param("updatedBy") Long updatedBy);
}
