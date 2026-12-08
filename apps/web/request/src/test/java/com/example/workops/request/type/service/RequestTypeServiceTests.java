package com.example.workops.request.type.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.example.workops.common.logging.OperationLogRecord;
import com.example.workops.common.logging.OperationLogger;
import com.example.workops.common.security.CurrentUserProvider;
import com.example.workops.common.security.LoginUserContext;
import com.example.workops.common.security.PermissionSetContext;
import com.example.workops.request.type.form.RequestTypeForm;
import com.example.workops.request.type.form.RequestTypeSearchForm;
import com.example.workops.request.type.mapper.RequestTypeMapper;
import com.example.workops.request.type.model.RequestTypeDetail;
import com.example.workops.request.type.model.RequestTypeListItem;
import java.lang.reflect.RecordComponent;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.web.server.ResponseStatusException;

@SpringJUnitConfig(RequestTypeServiceTests.RequestTypeServiceTestConfig.class)
class RequestTypeServiceTests {

  private static final Long COMPANY_ID = 1L;
  private static final Long MANAGER_USER_ID = 3L;
  private static final Long MASTER_VALUE_ID = 10L;
  @Autowired private RequestTypeService requestTypeService;

  @Autowired private RequestTypeMapper requestTypeMapper;

  @Autowired private OperationLogger operationLogger;

  @BeforeEach
  void setUp() {
    reset(requestTypeMapper, operationLogger);
    SecurityContextHolder.clearContext();
  }

  @AfterEach
  void tearDown() {
    SecurityContextHolder.clearContext();
  }

  @Test
  void managerCanFindList() {
    signIn(MANAGER_USER_ID, COMPANY_ID, permission("REQUEST_MANAGER", "管理者"));
    RequestTypeSearchForm searchForm = new RequestTypeSearchForm(true);
    RequestTypeListItem item = requestTypeListItem(false);
    when(requestTypeMapper.findListByCompanyIdAndSearchForm(COMPANY_ID, searchForm))
        .thenReturn(List.of(item));

    List<RequestTypeListItem> result = requestTypeService.findList(searchForm);

    assertThat(result).containsExactly(item);
    verify(requestTypeMapper).findListByCompanyIdAndSearchForm(COMPANY_ID, searchForm);
  }

  @Test
  void managerCanCreateRequestType() {
    signIn(MANAGER_USER_ID, COMPANY_ID, permission("REQUEST_MANAGER", "管理者"));
    when(requestTypeMapper.existsCodeByCompanyId(COMPANY_ID, "PURCHASE")).thenReturn(false);
    when(requestTypeMapper.findLastInsertId()).thenReturn(30L);

    requestTypeService.create(requestTypeForm());

    assertSuccessLog("REQUEST_TYPE_CREATE", 30L);
    verify(requestTypeMapper)
        .insertRequestType(
            COMPANY_ID,
            "PURCHASE",
            "購入申請",
            10,
            false,
            MANAGER_USER_ID,
            MANAGER_USER_ID);
  }

  @Test
  void managerCanUpdateActiveRequestType() {
    signIn(MANAGER_USER_ID, COMPANY_ID, permission("REQUEST_MANAGER", "管理者"));
    when(requestTypeMapper.findActiveByIdAndCompanyId(MASTER_VALUE_ID, COMPANY_ID))
        .thenReturn(Optional.of(requestTypeDetail(false)));

    requestTypeService.update(MASTER_VALUE_ID, requestTypeForm());

    assertSuccessLog("REQUEST_TYPE_UPDATE", MASTER_VALUE_ID);
    verify(requestTypeMapper)
        .updateActiveByIdAndCompanyId(MASTER_VALUE_ID, COMPANY_ID, "購入申請", 10, false, MANAGER_USER_ID);
  }

  @Test
  void managerCanDeleteActiveRequestType() {
    signIn(MANAGER_USER_ID, COMPANY_ID, permission("REQUEST_MANAGER", "管理者"));
    when(requestTypeMapper.findActiveByIdAndCompanyId(MASTER_VALUE_ID, COMPANY_ID))
        .thenReturn(Optional.of(requestTypeDetail(false)));

    requestTypeService.delete(MASTER_VALUE_ID);

    assertSuccessLog("REQUEST_TYPE_DELETE", MASTER_VALUE_ID);
    verify(requestTypeMapper)
        .logicalDeleteActiveByIdAndCompanyId(MASTER_VALUE_ID, COMPANY_ID, MANAGER_USER_ID);
  }

  @Test
  void managerCanRestoreDeletedRequestType() {
    signIn(MANAGER_USER_ID, COMPANY_ID, permission("REQUEST_MANAGER", "管理者"));
    when(requestTypeMapper.findDeletedByIdAndCompanyId(MASTER_VALUE_ID, COMPANY_ID))
        .thenReturn(Optional.of(requestTypeDetail(true)));

    requestTypeService.restore(MASTER_VALUE_ID);

    assertSuccessLog("REQUEST_TYPE_RESTORE", MASTER_VALUE_ID);
    verify(requestTypeMapper)
        .restoreDeletedByIdAndCompanyId(MASTER_VALUE_ID, COMPANY_ID, MANAGER_USER_ID);
  }

  @Test
  void duplicateCodeIsRejectedForCreate() {
    signIn(MANAGER_USER_ID, COMPANY_ID, permission("REQUEST_MANAGER", "管理者"));
    when(requestTypeMapper.existsCodeByCompanyId(COMPANY_ID, "PURCHASE")).thenReturn(true);

    assertThatThrownBy(() -> requestTypeService.create(requestTypeForm()))
        .isInstanceOfSatisfying(
            ResponseStatusException.class,
            exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    verify(requestTypeMapper, never())
        .insertRequestType(
            COMPANY_ID,
            "PURCHASE",
            "購入申請",
            10,
            false,
            MANAGER_USER_ID,
            MANAGER_USER_ID);
    assertRejectedLog("REQUEST_TYPE_CREATE", null, "DUPLICATE_MASTER_VALUE_CODE");
  }


  @Test
  void inactiveOrOtherCompanyRequestTypeCannotBeUpdatedOrDeleted() {
    signIn(MANAGER_USER_ID, COMPANY_ID, permission("REQUEST_MANAGER", "管理者"));
    when(requestTypeMapper.findActiveByIdAndCompanyId(MASTER_VALUE_ID, COMPANY_ID))
        .thenReturn(Optional.empty());

    assertThatThrownBy(
            () -> requestTypeService.update(MASTER_VALUE_ID, requestTypeForm()))
        .isInstanceOfSatisfying(
            ResponseStatusException.class,
            exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    assertThatThrownBy(() -> requestTypeService.delete(MASTER_VALUE_ID))
        .isInstanceOfSatisfying(
            ResponseStatusException.class,
            exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    verify(requestTypeMapper, never())
        .updateActiveByIdAndCompanyId(MASTER_VALUE_ID, COMPANY_ID, "購入申請", 10, false, MANAGER_USER_ID);
    verify(requestTypeMapper, never())
        .logicalDeleteActiveByIdAndCompanyId(MASTER_VALUE_ID, COMPANY_ID, MANAGER_USER_ID);
    assertRejectedLogs(
        List.of("REQUEST_TYPE_UPDATE", "REQUEST_TYPE_DELETE"),
        List.of(MASTER_VALUE_ID, MASTER_VALUE_ID),
        List.of("MASTER_VALUE_NOT_FOUND_OR_FORBIDDEN", "MASTER_VALUE_NOT_FOUND_OR_FORBIDDEN"));
  }

  @Test
  void activeOrOtherCompanyRequestTypeCannotBeRestored() {
    signIn(MANAGER_USER_ID, COMPANY_ID, permission("REQUEST_MANAGER", "管理者"));
    when(requestTypeMapper.findDeletedByIdAndCompanyId(MASTER_VALUE_ID, COMPANY_ID))
        .thenReturn(Optional.empty());

    assertThatThrownBy(() -> requestTypeService.restore(MASTER_VALUE_ID))
        .isInstanceOfSatisfying(
            ResponseStatusException.class,
            exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    verify(requestTypeMapper, never())
        .restoreDeletedByIdAndCompanyId(MASTER_VALUE_ID, COMPANY_ID, MANAGER_USER_ID);
    assertRejectedLog(
        "REQUEST_TYPE_RESTORE", MASTER_VALUE_ID, "MASTER_VALUE_NOT_FOUND_OR_NOT_DELETED");
  }

  @Test
  void viewerCannotExecuteRequestTypeOperations() {
    signIn(4L, COMPANY_ID, permission("REQUEST_VIEWER", "閲覧者"));

    assertThatThrownBy(
            () -> requestTypeService.findList(new RequestTypeSearchForm(false)))
        .isInstanceOf(AccessDeniedException.class);
    assertThatThrownBy(() -> requestTypeService.create(requestTypeForm()))
        .isInstanceOf(AccessDeniedException.class);
    assertThatThrownBy(
            () -> requestTypeService.update(MASTER_VALUE_ID, requestTypeForm()))
        .isInstanceOf(AccessDeniedException.class);
    assertThatThrownBy(() -> requestTypeService.delete(MASTER_VALUE_ID))
        .isInstanceOf(AccessDeniedException.class);
    assertThatThrownBy(() -> requestTypeService.restore(MASTER_VALUE_ID))
        .isInstanceOf(AccessDeniedException.class);
    verifyNoInteractions(requestTypeMapper);
    verifyNoInteractions(operationLogger);
  }

  @Test
  void editorCannotExecuteRequestTypeOperations() {
    signIn(5L, COMPANY_ID, permission("REQUEST_EDITOR", "編集者"));

    assertThatThrownBy(
            () -> requestTypeService.findList(new RequestTypeSearchForm(false)))
        .isInstanceOf(AccessDeniedException.class);
    assertThatThrownBy(() -> requestTypeService.create(requestTypeForm()))
        .isInstanceOf(AccessDeniedException.class);
    assertThatThrownBy(
            () -> requestTypeService.update(MASTER_VALUE_ID, requestTypeForm()))
        .isInstanceOf(AccessDeniedException.class);
    assertThatThrownBy(() -> requestTypeService.delete(MASTER_VALUE_ID))
        .isInstanceOf(AccessDeniedException.class);
    assertThatThrownBy(() -> requestTypeService.restore(MASTER_VALUE_ID))
        .isInstanceOf(AccessDeniedException.class);
    verifyNoInteractions(requestTypeMapper);
    verifyNoInteractions(operationLogger);
  }

  private void assertSuccessLog(String operation, Long targetId) {
    ArgumentCaptor<OperationLogRecord> captor = ArgumentCaptor.forClass(OperationLogRecord.class);
    verify(operationLogger).logSuccess(captor.capture());
    assertOperationLogRecord(captor.getValue(), operation, targetId, null, null);
  }

  private void assertRejectedLog(String operation, Long targetId, String reasonCode) {
    ArgumentCaptor<OperationLogRecord> captor = ArgumentCaptor.forClass(OperationLogRecord.class);
    verify(operationLogger).logRejected(captor.capture());
    assertOperationLogRecord(
        captor.getValue(), operation, targetId, reasonCode, "ResponseStatusException");
  }

  private void assertRejectedLogs(
      List<String> operations, List<Long> targetIds, List<String> reasonCodes) {
    ArgumentCaptor<OperationLogRecord> captor = ArgumentCaptor.forClass(OperationLogRecord.class);
    verify(operationLogger, times(operations.size())).logRejected(captor.capture());

    List<OperationLogRecord> records = captor.getAllValues();
    for (int i = 0; i < records.size(); i++) {
      assertOperationLogRecord(
          records.get(i),
          operations.get(i),
          targetIds.get(i),
          reasonCodes.get(i),
          "ResponseStatusException");
    }
  }

  private void assertOperationLogRecord(
      OperationLogRecord record,
      String operation,
      Long targetId,
      String reasonCode,
      String exceptionType) {
    assertThat(record.loginUserContext().companyId()).isEqualTo(COMPANY_ID);
    assertThat(record.operation()).isEqualTo(operation);
    assertThat(record.targetType()).isEqualTo("REQUEST_TYPE");
    assertThat(record.targetId()).isEqualTo(targetId);
    assertThat(record.reasonCode()).isEqualTo(reasonCode);
    assertThat(record.reasonCommentPresent()).isFalse();
    assertThat(record.exceptionType()).isEqualTo(exceptionType);
    assertThat(record.getClass().getRecordComponents())
        .extracting(RecordComponent::getName)
        .doesNotContain("masterName", "name", "email", "fullName", "content");
  }

  private void signIn(Long userId, Long companyId, PermissionSetContext permissionSet) {
    LoginUserContext loginUserContext =
        new LoginUserContext(
            userId,
            "test-user",
            "test-user",
            "test-user@example.local",
            "TENANT",
            companyId,
            List.of(permissionSet));
    SecurityContextHolder.getContext()
        .setAuthentication(
            new UsernamePasswordAuthenticationToken(
                loginUserContext, null, List.of(new SimpleGrantedAuthority(permissionSet.code()))));
  }

  private PermissionSetContext permission(String code, String name) {
    return new PermissionSetContext(code, name);
  }

  private RequestTypeForm requestTypeForm() {
    return new RequestTypeForm("PURCHASE", "購入申請", 10, false);
  }

  private RequestTypeDetail requestTypeDetail(Boolean isDeleted) {
    return new RequestTypeDetail(
        MASTER_VALUE_ID,
        "PURCHASE",
        "購入申請",
        10,
        false,
        isDeleted,
        LocalDateTime.of(2026, 5, 1, 9, 0),
        LocalDateTime.of(2026, 5, 1, 9, 0));
  }

  private RequestTypeListItem requestTypeListItem(Boolean isDeleted) {
    return new RequestTypeListItem(
        MASTER_VALUE_ID,
        "PURCHASE",
        "購入申請",
        10,
        false,
        isDeleted,
        LocalDateTime.of(2026, 5, 1, 9, 0),
        LocalDateTime.of(2026, 5, 1, 9, 0));
  }

  @Configuration
  @EnableMethodSecurity
  static class RequestTypeServiceTestConfig {

    @Bean
    CurrentUserProvider currentUserProvider() {
      return new CurrentUserProvider();
    }

    @Bean
    RequestTypeMapper requestTypeMapper() {
      return mock(RequestTypeMapper.class);
    }

    @Bean
    OperationLogger operationLogger() {
      return mock(OperationLogger.class);
    }

    @Bean
    RequestTypeService requestTypeService(
        CurrentUserProvider currentUserProvider,
        RequestTypeMapper requestTypeMapper,
        OperationLogger operationLogger) {
      return new RequestTypeService(
          currentUserProvider, requestTypeMapper, operationLogger);
    }
  }
}
