package com.example.workops.request.type.mapper;

import com.example.workops.request.type.form.RequestTypeSearchForm;
import com.example.workops.request.type.model.RequestTypeDetail;
import com.example.workops.request.type.model.RequestTypeListItem;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 申請種別マスタ管理のSQLを実行するMapper。 */
@Mapper
public interface RequestTypeMapper {

  long countByCompanyId(@Param("companyId") Long companyId);

  Long findLastInsertId();

  List<RequestTypeListItem> findListByCompanyIdAndSearchForm(
      @Param("companyId") Long companyId,
      @Param("requestTypeSearchForm")
          RequestTypeSearchForm requestTypeSearchForm);

  Optional<RequestTypeDetail> findActiveByIdAndCompanyId(
      @Param("id") Long id, @Param("companyId") Long companyId);

  Optional<RequestTypeDetail> findDeletedByIdAndCompanyId(
      @Param("id") Long id, @Param("companyId") Long companyId);

  boolean existsCodeByCompanyId(@Param("companyId") Long companyId, @Param("code") String code);

  int insertRequestType(
      @Param("companyId") Long companyId,
      @Param("code") String code,
      @Param("name") String name,
      @Param("sortOrder") Integer sortOrder,
      @Param("purchaseRequired") boolean purchaseRequired,
      @Param("createdBy") Long createdBy,
      @Param("updatedBy") Long updatedBy);

  int updateActiveByIdAndCompanyId(
      @Param("id") Long id,
      @Param("companyId") Long companyId,
      @Param("name") String name,
      @Param("sortOrder") Integer sortOrder,
      @Param("purchaseRequired") boolean purchaseRequired,
      @Param("updatedBy") Long updatedBy);

  int logicalDeleteActiveByIdAndCompanyId(
      @Param("id") Long id, @Param("companyId") Long companyId, @Param("updatedBy") Long updatedBy);

  int restoreDeletedByIdAndCompanyId(
      @Param("id") Long id, @Param("companyId") Long companyId, @Param("updatedBy") Long updatedBy);
}
