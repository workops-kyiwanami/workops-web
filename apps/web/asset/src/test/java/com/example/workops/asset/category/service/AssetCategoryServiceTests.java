package com.example.workops.asset.category.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.example.workops.asset.category.form.AssetCategoryForm;
import com.example.workops.asset.category.form.AssetCategorySearchForm;
import com.example.workops.asset.category.mapper.AssetCategoryMapper;
import com.example.workops.asset.category.model.AssetCategoryDetail;
import com.example.workops.asset.category.model.AssetCategoryListItem;
import com.example.workops.common.logging.OperationLogRecord;
import com.example.workops.common.logging.OperationLogger;
import com.example.workops.common.security.CurrentUserProvider;
import com.example.workops.common.security.LoginUserContext;
import com.example.workops.common.security.PermissionSetContext;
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

@SpringJUnitConfig(AssetCategoryServiceTests.AssetCategoryServiceTestConfig.class)
class AssetCategoryServiceTests {

  private static final Long COMPANY_ID = 1L;
  private static final Long MANAGER_USER_ID = 3L;
  private static final Long MASTER_VALUE_ID = 10L;
  @Autowired private AssetCategoryService assetCategoryService;

  @Autowired private AssetCategoryMapper assetCategoryMapper;

  @Autowired private OperationLogger operationLogger;

  @BeforeEach
  void setUp() {
    reset(assetCategoryMapper, operationLogger);
    SecurityContextHolder.clearContext();
  }

  @AfterEach
  void tearDown() {
    SecurityContextHolder.clearContext();
  }

  @Test
  void managerCanFindList() {
    signIn(MANAGER_USER_ID, COMPANY_ID, permission("ASSET_MANAGER", "管理者"));
    AssetCategorySearchForm searchForm = new AssetCategorySearchForm(true);
    AssetCategoryListItem item = assetCategoryListItem(false);
    when(assetCategoryMapper.findListByCompanyIdAndSearchForm(COMPANY_ID, searchForm))
        .thenReturn(List.of(item));

    List<AssetCategoryListItem> result = assetCategoryService.findList(searchForm);

    assertThat(result).containsExactly(item);
    verify(assetCategoryMapper).findListByCompanyIdAndSearchForm(COMPANY_ID, searchForm);
  }

  @Test
  void managerCanCreateAssetCategory() {
    signIn(MANAGER_USER_ID, COMPANY_ID, permission("ASSET_MANAGER", "管理者"));
    when(assetCategoryMapper.existsCodeByCompanyId(COMPANY_ID, "LAPTOP")).thenReturn(false);
    when(assetCategoryMapper.findLastInsertId()).thenReturn(30L);

    assetCategoryService.create(assetCategoryForm());

    assertSuccessLog("ASSET_CATEGORY_CREATE", 30L);
    verify(assetCategoryMapper)
        .insertAssetCategory(
            COMPANY_ID, "LAPTOP", "ノートPC", 10, MANAGER_USER_ID, MANAGER_USER_ID);
  }

  @Test
  void managerCanUpdateActiveAssetCategory() {
    signIn(MANAGER_USER_ID, COMPANY_ID, permission("ASSET_MANAGER", "管理者"));
    when(assetCategoryMapper.findActiveByIdAndCompanyId(MASTER_VALUE_ID, COMPANY_ID))
        .thenReturn(Optional.of(assetCategoryDetail(false)));

    assetCategoryService.update(MASTER_VALUE_ID, assetCategoryForm());

    assertSuccessLog("ASSET_CATEGORY_UPDATE", MASTER_VALUE_ID);
    verify(assetCategoryMapper)
        .updateActiveByIdAndCompanyId(MASTER_VALUE_ID, COMPANY_ID, "ノートPC", 10, MANAGER_USER_ID);
  }

  @Test
  void managerCanDeleteActiveAssetCategory() {
    signIn(MANAGER_USER_ID, COMPANY_ID, permission("ASSET_MANAGER", "管理者"));
    when(assetCategoryMapper.findActiveByIdAndCompanyId(MASTER_VALUE_ID, COMPANY_ID))
        .thenReturn(Optional.of(assetCategoryDetail(false)));

    assetCategoryService.delete(MASTER_VALUE_ID);

    assertSuccessLog("ASSET_CATEGORY_DELETE", MASTER_VALUE_ID);
    verify(assetCategoryMapper)
        .logicalDeleteActiveByIdAndCompanyId(MASTER_VALUE_ID, COMPANY_ID, MANAGER_USER_ID);
  }

  @Test
  void managerCanRestoreDeletedAssetCategory() {
    signIn(MANAGER_USER_ID, COMPANY_ID, permission("ASSET_MANAGER", "管理者"));
    when(assetCategoryMapper.findDeletedByIdAndCompanyId(MASTER_VALUE_ID, COMPANY_ID))
        .thenReturn(Optional.of(assetCategoryDetail(true)));

    assetCategoryService.restore(MASTER_VALUE_ID);

    assertSuccessLog("ASSET_CATEGORY_RESTORE", MASTER_VALUE_ID);
    verify(assetCategoryMapper)
        .restoreDeletedByIdAndCompanyId(MASTER_VALUE_ID, COMPANY_ID, MANAGER_USER_ID);
  }

  @Test
  void duplicateCodeIsRejectedForCreate() {
    signIn(MANAGER_USER_ID, COMPANY_ID, permission("ASSET_MANAGER", "管理者"));
    when(assetCategoryMapper.existsCodeByCompanyId(COMPANY_ID, "LAPTOP")).thenReturn(true);

    assertThatThrownBy(() -> assetCategoryService.create(assetCategoryForm()))
        .isInstanceOfSatisfying(
            ResponseStatusException.class,
            exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    verify(assetCategoryMapper, never())
        .insertAssetCategory(
            COMPANY_ID, "LAPTOP", "ノートPC", 10, MANAGER_USER_ID, MANAGER_USER_ID);
    assertRejectedLog("ASSET_CATEGORY_CREATE", null, "DUPLICATE_MASTER_VALUE_CODE");
  }


  @Test
  void inactiveOrOtherCompanyAssetCategoryCannotBeUpdatedOrDeleted() {
    signIn(MANAGER_USER_ID, COMPANY_ID, permission("ASSET_MANAGER", "管理者"));
    when(assetCategoryMapper.findActiveByIdAndCompanyId(MASTER_VALUE_ID, COMPANY_ID))
        .thenReturn(Optional.empty());

    assertThatThrownBy(
            () -> assetCategoryService.update(MASTER_VALUE_ID, assetCategoryForm()))
        .isInstanceOfSatisfying(
            ResponseStatusException.class,
            exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    assertThatThrownBy(() -> assetCategoryService.delete(MASTER_VALUE_ID))
        .isInstanceOfSatisfying(
            ResponseStatusException.class,
            exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    verify(assetCategoryMapper, never())
        .updateActiveByIdAndCompanyId(MASTER_VALUE_ID, COMPANY_ID, "ノートPC", 10, MANAGER_USER_ID);
    verify(assetCategoryMapper, never())
        .logicalDeleteActiveByIdAndCompanyId(MASTER_VALUE_ID, COMPANY_ID, MANAGER_USER_ID);
    assertRejectedLogs(
        List.of("ASSET_CATEGORY_UPDATE", "ASSET_CATEGORY_DELETE"),
        List.of(MASTER_VALUE_ID, MASTER_VALUE_ID),
        List.of("MASTER_VALUE_NOT_FOUND_OR_FORBIDDEN", "MASTER_VALUE_NOT_FOUND_OR_FORBIDDEN"));
  }

  @Test
  void activeOrOtherCompanyAssetCategoryCannotBeRestored() {
    signIn(MANAGER_USER_ID, COMPANY_ID, permission("ASSET_MANAGER", "管理者"));
    when(assetCategoryMapper.findDeletedByIdAndCompanyId(MASTER_VALUE_ID, COMPANY_ID))
        .thenReturn(Optional.empty());

    assertThatThrownBy(() -> assetCategoryService.restore(MASTER_VALUE_ID))
        .isInstanceOfSatisfying(
            ResponseStatusException.class,
            exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    verify(assetCategoryMapper, never())
        .restoreDeletedByIdAndCompanyId(MASTER_VALUE_ID, COMPANY_ID, MANAGER_USER_ID);
    assertRejectedLog(
        "ASSET_CATEGORY_RESTORE", MASTER_VALUE_ID, "MASTER_VALUE_NOT_FOUND_OR_NOT_DELETED");
  }

  @Test
  void viewerCannotExecuteAssetCategoryOperations() {
    signIn(4L, COMPANY_ID, permission("ASSET_VIEWER", "閲覧者"));

    assertThatThrownBy(
            () -> assetCategoryService.findList(new AssetCategorySearchForm(false)))
        .isInstanceOf(AccessDeniedException.class);
    assertThatThrownBy(() -> assetCategoryService.create(assetCategoryForm()))
        .isInstanceOf(AccessDeniedException.class);
    assertThatThrownBy(
            () -> assetCategoryService.update(MASTER_VALUE_ID, assetCategoryForm()))
        .isInstanceOf(AccessDeniedException.class);
    assertThatThrownBy(() -> assetCategoryService.delete(MASTER_VALUE_ID))
        .isInstanceOf(AccessDeniedException.class);
    assertThatThrownBy(() -> assetCategoryService.restore(MASTER_VALUE_ID))
        .isInstanceOf(AccessDeniedException.class);
    verifyNoInteractions(assetCategoryMapper);
    verifyNoInteractions(operationLogger);
  }

  @Test
  void editorCannotExecuteAssetCategoryOperations() {
    signIn(5L, COMPANY_ID, permission("ASSET_EDITOR", "編集者"));

    assertThatThrownBy(
            () -> assetCategoryService.findList(new AssetCategorySearchForm(false)))
        .isInstanceOf(AccessDeniedException.class);
    assertThatThrownBy(() -> assetCategoryService.create(assetCategoryForm()))
        .isInstanceOf(AccessDeniedException.class);
    assertThatThrownBy(
            () -> assetCategoryService.update(MASTER_VALUE_ID, assetCategoryForm()))
        .isInstanceOf(AccessDeniedException.class);
    assertThatThrownBy(() -> assetCategoryService.delete(MASTER_VALUE_ID))
        .isInstanceOf(AccessDeniedException.class);
    assertThatThrownBy(() -> assetCategoryService.restore(MASTER_VALUE_ID))
        .isInstanceOf(AccessDeniedException.class);
    verifyNoInteractions(assetCategoryMapper);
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
    assertThat(record.targetType()).isEqualTo("ASSET_CATEGORY");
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

  private AssetCategoryForm assetCategoryForm() {
    return new AssetCategoryForm("LAPTOP", "ノートPC", 10);
  }

  private AssetCategoryDetail assetCategoryDetail(Boolean isDeleted) {
    return new AssetCategoryDetail(
        MASTER_VALUE_ID,
        "LAPTOP",
        "ノートPC",
        10,
        isDeleted,
        LocalDateTime.of(2026, 5, 1, 9, 0),
        LocalDateTime.of(2026, 5, 1, 9, 0));
  }

  private AssetCategoryListItem assetCategoryListItem(Boolean isDeleted) {
    return new AssetCategoryListItem(
        MASTER_VALUE_ID,
        "LAPTOP",
        "ノートPC",
        10,
        isDeleted,
        LocalDateTime.of(2026, 5, 1, 9, 0),
        LocalDateTime.of(2026, 5, 1, 9, 0));
  }

  @Configuration
  @EnableMethodSecurity
  static class AssetCategoryServiceTestConfig {

    @Bean
    CurrentUserProvider currentUserProvider() {
      return new CurrentUserProvider();
    }

    @Bean
    AssetCategoryMapper assetCategoryMapper() {
      return mock(AssetCategoryMapper.class);
    }

    @Bean
    OperationLogger operationLogger() {
      return mock(OperationLogger.class);
    }

    @Bean
    AssetCategoryService assetCategoryService(
        CurrentUserProvider currentUserProvider,
        AssetCategoryMapper assetCategoryMapper,
        OperationLogger operationLogger) {
      return new AssetCategoryService(
          currentUserProvider, assetCategoryMapper, operationLogger);
    }
  }
}
