package com.example.workops.request.purchase.mapper;

import com.example.workops.request.purchase.model.PurchaseRequestDetail;
import com.example.workops.request.purchase.model.RequestPurchaseOutboxItem;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 申請の購買状況と、購買への送信待ちのSQLを実行するMapper。 */
@Mapper
public interface RequestPurchaseMapper {

  boolean existsPurchaseRequiredRequestType(
      @Param("requestTypeId") Long requestTypeId, @Param("companyId") Long companyId);

  int markAwaitingArrangementByIdAndCompanyId(
      @Param("id") Long id, @Param("companyId") Long companyId);

  int insertOutbox(@Param("companyId") Long companyId, @Param("requestId") Long requestId);

  List<RequestPurchaseOutboxItem> findUnsentOutboxForUpdate(@Param("limit") int limit);

  int markOutboxSent(@Param("id") Long id);

  Optional<PurchaseRequestDetail> findPurchaseRequestByIdAndCompanyId(
      @Param("id") Long id, @Param("companyId") Long companyId);

  boolean existsPurchaseStatusCode(@Param("code") String code);

  int updatePurchaseStatusByIdAndCompanyId(
      @Param("id") Long id, @Param("companyId") Long companyId, @Param("code") String code);
}
