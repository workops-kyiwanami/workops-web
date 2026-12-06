package com.example.workops.request.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.workops.admin.company.spi.BusinessDataCount;
import com.example.workops.request.mapper.RequestMapper;
import com.example.workops.request.type.mapper.RequestTypeMasterMapper;
import org.junit.jupiter.api.Test;

class RequestTenantModuleTests {

  private static final Long COMPANY_ID = 30L;
  private static final Long USER_ID = 7L;

  private final RequestMapper requestMapper = mock(RequestMapper.class);
  private final RequestTypeMasterMapper requestTypeMasterMapper =
      mock(RequestTypeMasterMapper.class);
  private final RequestTenantModule requestTenantModule =
      new RequestTenantModule(requestMapper, requestTypeMasterMapper);

  @Test
  void initializeTenantInsertsThreeRequestTypesForCompany() {
    requestTenantModule.initializeTenant(COMPANY_ID, USER_ID);

    verify(requestTypeMasterMapper, times(3))
        .insertRequestType(eq(COMPANY_ID), anyString(), anyString(), anyInt(), eq(USER_ID), eq(USER_ID));
    verify(requestTypeMasterMapper)
        .insertRequestType(COMPANY_ID, "EQUIPMENT_PURCHASE", "備品購入申請", 10, USER_ID, USER_ID);
  }

  @Test
  void countByCompanyIdReturnsRequestsThenRequestTypes() {
    when(requestMapper.countByCompanyId(COMPANY_ID)).thenReturn(2L);
    when(requestTypeMasterMapper.countByCompanyId(COMPANY_ID)).thenReturn(3L);

    assertThat(requestTenantModule.countByCompanyId(COMPANY_ID))
        .containsExactly(new BusinessDataCount("申請", 2L), new BusinessDataCount("申請種別", 3L));
    assertThat(requestTenantModule.displayOrder()).isEqualTo(10);
  }
}
