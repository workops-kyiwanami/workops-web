package com.example.workops.request.service;

import com.example.workops.admin.company.model.CompanyDataCount;
import com.example.workops.admin.company.service.TenantInitializationService;
import com.example.workops.request.mapper.RequestMapper;
import com.example.workops.request.type.mapper.RequestTypeMapper;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** 会社管理に、申請モジュールのマスタ初期値と件数を提供する。 */
@Service
public class RequestTenantInitializationService implements TenantInitializationService {

  private static final int SORT_ORDER = 10;

  private static final List<InitialRequestType> INITIAL_REQUEST_TYPES =
      List.of(
          new InitialRequestType("EQUIPMENT_PURCHASE", "備品購入申請", 10, true),
          new InitialRequestType("REPAIR_REQUEST", "修理依頼申請", 20, false),
          new InitialRequestType("DISPOSAL_REQUEST", "廃棄申請", 30, false));

  private final RequestMapper requestMapper;
  private final RequestTypeMapper requestTypeMapper;

  public RequestTenantInitializationService(
      RequestMapper requestMapper, RequestTypeMapper requestTypeMapper) {
    this.requestMapper = requestMapper;
    this.requestTypeMapper = requestTypeMapper;
  }

  @Override
  public int sortOrder() {
    return SORT_ORDER;
  }

  @Override
  @Transactional(propagation = Propagation.MANDATORY)
  public void initializeTenant(Long companyId, Long currentUserId) {
    for (InitialRequestType requestType : INITIAL_REQUEST_TYPES) {
      requestTypeMapper.insertRequestType(
          companyId,
          requestType.code(),
          requestType.name(),
          requestType.sortOrder(),
          requestType.purchaseRequired(),
          currentUserId,
          currentUserId);
    }
  }

  @Override
  public List<CompanyDataCount> countByCompanyId(Long companyId) {
    return List.of(
        new CompanyDataCount("申請", requestMapper.countByCompanyId(companyId)),
        new CompanyDataCount("申請種別", requestTypeMapper.countByCompanyId(companyId)));
  }

  private record InitialRequestType(
      String code, String name, int sortOrder, boolean purchaseRequired) {}
}
