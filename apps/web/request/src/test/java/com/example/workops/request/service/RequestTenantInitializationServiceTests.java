package com.example.workops.request.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.workops.admin.company.model.CompanyDataCount;
import com.example.workops.request.mapper.RequestMapper;
import com.example.workops.request.type.mapper.RequestTypeMapper;
import org.junit.jupiter.api.Test;

class RequestTenantInitializationServiceTests {

  private static final Long COMPANY_ID = 30L;
  private static final Long USER_ID = 7L;

  private final RequestMapper requestMapper = mock(RequestMapper.class);
  private final RequestTypeMapper requestTypeMapper =
      mock(RequestTypeMapper.class);
  private final RequestTenantInitializationService requestTenantInitializationService =
      new RequestTenantInitializationService(requestMapper, requestTypeMapper);

  @Test
  void initializeTenantInsertsThreeRequestTypesForCompany() {
    requestTenantInitializationService.initializeTenant(COMPANY_ID, USER_ID);

    verify(requestTypeMapper, times(3))
        .insertRequestType(eq(COMPANY_ID), anyString(), anyString(), anyInt(), anyBoolean(), eq(USER_ID), eq(USER_ID));
    verify(requestTypeMapper)
        .insertRequestType(COMPANY_ID, "EQUIPMENT_PURCHASE", "備品購入申請", 10, true, USER_ID, USER_ID);
  }

  @Test
  void countByCompanyIdReturnsRequestsThenRequestTypes() {
    when(requestMapper.countByCompanyId(COMPANY_ID)).thenReturn(2L);
    when(requestTypeMapper.countByCompanyId(COMPANY_ID)).thenReturn(3L);

    assertThat(requestTenantInitializationService.countByCompanyId(COMPANY_ID))
        .containsExactly(new CompanyDataCount("申請", 2L), new CompanyDataCount("申請種別", 3L));
    assertThat(requestTenantInitializationService.sortOrder()).isEqualTo(10);
  }
}
