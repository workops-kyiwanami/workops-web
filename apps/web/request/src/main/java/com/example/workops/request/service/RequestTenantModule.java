package com.example.workops.request.service;

import com.example.workops.admin.company.spi.BusinessDataCount;
import com.example.workops.admin.company.spi.TenantBusinessModule;
import com.example.workops.request.mapper.RequestMapper;
import com.example.workops.request.type.mapper.RequestTypeMasterMapper;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** 会社管理に、申請モジュールのマスタ初期値と件数を提供する。 */
@Component
public class RequestTenantModule implements TenantBusinessModule {

  private static final int DISPLAY_ORDER = 10;

  private static final List<InitialRequestType> INITIAL_REQUEST_TYPES =
      List.of(
          new InitialRequestType("EQUIPMENT_PURCHASE", "備品購入申請", 10),
          new InitialRequestType("REPAIR_REQUEST", "修理依頼申請", 20),
          new InitialRequestType("DISPOSAL_REQUEST", "廃棄申請", 30));

  private final RequestMapper requestMapper;
  private final RequestTypeMasterMapper requestTypeMasterMapper;

  public RequestTenantModule(
      RequestMapper requestMapper, RequestTypeMasterMapper requestTypeMasterMapper) {
    this.requestMapper = requestMapper;
    this.requestTypeMasterMapper = requestTypeMasterMapper;
  }

  @Override
  public int displayOrder() {
    return DISPLAY_ORDER;
  }

  @Override
  @Transactional(propagation = Propagation.MANDATORY)
  public void initializeTenant(Long companyId, Long currentUserId) {
    for (InitialRequestType requestType : INITIAL_REQUEST_TYPES) {
      requestTypeMasterMapper.insertRequestType(
          companyId,
          requestType.code(),
          requestType.name(),
          requestType.sortOrder(),
          currentUserId,
          currentUserId);
    }
  }

  @Override
  public List<BusinessDataCount> countByCompanyId(Long companyId) {
    return List.of(
        new BusinessDataCount("申請", requestMapper.countByCompanyId(companyId)),
        new BusinessDataCount("申請種別", requestTypeMasterMapper.countByCompanyId(companyId)));
  }

  private record InitialRequestType(String code, String name, int sortOrder) {}
}
