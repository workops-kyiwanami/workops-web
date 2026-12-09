package com.example.workops.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.workops.admin.user.service.UserQueryService;
import com.example.workops.asset.intake.mapper.AssetIntakeMapper;
import com.example.workops.asset.intake.model.AssetIntakeRegistration;
import com.example.workops.asset.intake.service.AssetIntakeCommandService;
import com.example.workops.request.mapper.RequestMapper;
import com.example.workops.request.purchase.mapper.RequestPurchaseMapper;
import com.example.workops.request.purchase.service.RequestPurchaseService;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** 購買との連携（承認時の送信待ち、購買状況、資産登録待ち、利用者の写し）を実DBで確認する。 */
class RequestPurchaseIntegrationTests extends MapperIntegrationTestBase {

  private static final Long KTHM = 1L;
  private static final Long AOBA = 2L;
  private static final Long EQUIPMENT_PURCHASE_TYPE_ID = 1L;
  private static final Long REPAIR_REQUEST_TYPE_ID = 2L;

  @Autowired private RequestMapper requestMapper;

  @Autowired private RequestPurchaseMapper requestPurchaseMapper;

  @Autowired private RequestPurchaseService requestPurchaseService;

  @Autowired private AssetIntakeCommandService assetIntakeCommandService;

  @Autowired private AssetIntakeMapper assetIntakeMapper;

  @Autowired private UserQueryService userQueryService;

  @Test
  void approvingPurchaseRequiredRequestWritesOutboxAndAwaitingArrangement() {
    Long requestId = approve(EQUIPMENT_PURCHASE_TYPE_ID);

    requestPurchaseService.recordApproval(requestId, EQUIPMENT_PURCHASE_TYPE_ID, KTHM);

    assertThat(requestMapper.findDetailByIdAndCompanyId(requestId, KTHM).orElseThrow().purchaseStatusName())
        .isEqualTo("手配待ち");
    assertThat(requestMapper.findDetailByIdAndCompanyId(requestId, KTHM).orElseThrow().purchaseStatusCode())
        .isEqualTo("AWAITING_ARRANGEMENT");
    assertThat(requestMapper.findListByCompanyId(KTHM))
        .filteredOn(item -> item.id().equals(requestId))
        .singleElement()
        .satisfies(
            item -> {
              assertThat(item.purchaseStatusCode()).isEqualTo("AWAITING_ARRANGEMENT");
              assertThat(item.purchaseStatusName()).isEqualTo("手配待ち");
            });
    assertThat(requestPurchaseMapper.findUnsentOutboxForUpdate(100))
        .anySatisfy(
            item -> {
              assertThat(item.requestId()).isEqualTo(requestId);
              assertThat(item.companyId()).isEqualTo(KTHM);
            });
    var purchaseRequest = requestPurchaseService.findPurchaseRequest(KTHM, requestId).orElseThrow();
    assertThat(purchaseRequest.detail().approvedAt()).isNotNull();
    assertThat(purchaseRequest.detail().purchaseStatusCode()).isEqualTo("AWAITING_ARRANGEMENT");
    assertThat(requestPurchaseService.findPurchaseRequest(AOBA, requestId)).isEmpty();
  }

  @Test
  void approvingOtherRequestTypeDoesNotWriteOutbox() {
    Long requestId = approve(REPAIR_REQUEST_TYPE_ID);

    requestPurchaseService.recordApproval(requestId, REPAIR_REQUEST_TYPE_ID, KTHM);

    assertThat(requestMapper.findDetailByIdAndCompanyId(requestId, KTHM).orElseThrow().purchaseStatusName())
        .isNull();
    assertThat(requestPurchaseMapper.findUnsentOutboxForUpdate(100))
        .noneSatisfy(item -> assertThat(item.requestId()).isEqualTo(requestId));
    assertThat(requestPurchaseService.findPurchaseRequest(KTHM, requestId)).isEmpty();
  }

  @Test
  void sentOutboxIsNotPickedAgain() {
    Long requestId = approve(EQUIPMENT_PURCHASE_TYPE_ID);
    requestPurchaseService.recordApproval(requestId, EQUIPMENT_PURCHASE_TYPE_ID, KTHM);
    Long outboxId =
        requestPurchaseMapper.findUnsentOutboxForUpdate(100).stream()
            .filter(item -> item.requestId().equals(requestId))
            .findFirst()
            .orElseThrow()
            .id();

    requestPurchaseMapper.markOutboxSent(outboxId);

    assertThat(requestPurchaseMapper.findUnsentOutboxForUpdate(100))
        .noneSatisfy(item -> assertThat(item.id()).isEqualTo(outboxId));
  }

  @Test
  void purchaseStatusIsUpdatedOnlyInsideCompanyWithKnownCode() {
    Long requestId = approve(EQUIPMENT_PURCHASE_TYPE_ID);
    requestPurchaseService.recordApproval(requestId, EQUIPMENT_PURCHASE_TYPE_ID, KTHM);

    requestPurchaseService.updatePurchaseStatus(KTHM, requestId, "ORDERED");

    assertThat(requestMapper.findDetailByIdAndCompanyId(requestId, KTHM).orElseThrow().purchaseStatusName())
        .isEqualTo("手配中");
    assertThatThrownBy(() -> requestPurchaseService.updatePurchaseStatus(AOBA, requestId, "DELIVERED"))
        .isInstanceOfSatisfying(
            ResponseStatusException.class,
            exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    assertThatThrownBy(() -> requestPurchaseService.updatePurchaseStatus(KTHM, requestId, "UNKNOWN"))
        .isInstanceOfSatisfying(
            ResponseStatusException.class,
            exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
  }

  @Test
  void assetIntakeRegistrationIsIdempotentPerReceiptAndCompany() {
    Long requestId = approve(EQUIPMENT_PURCHASE_TYPE_ID);
    AssetIntakeRegistration registration =
        new AssetIntakeRegistration("ノートPC", 2, requestId, 501L, 9001L);

    Long first = assetIntakeCommandService.register(KTHM, registration);
    Long second = assetIntakeCommandService.register(KTHM, registration);

    assertThat(second).isEqualTo(first);
    assertThat(assetIntakeMapper.countPendingByCompanyId(KTHM))
        .isEqualTo(assetIntakeMapper.findPendingListByCompanyId(KTHM).size());
    assertThat(assetIntakeMapper.countPendingByCompanyId(AOBA))
        .isEqualTo(assetIntakeMapper.findPendingListByCompanyId(AOBA).size());
    assertThat(assetIntakeMapper.findPendingListByCompanyId(KTHM))
        .filteredOn(item -> item.receiptId().equals(9001L))
        .hasSize(1);
    assertThat(assetIntakeMapper.findPendingByIdAndCompanyId(first, AOBA)).isEmpty();
  }

  @Test
  void userCopyIncludesPurchasePermissionSetsAndExcludesPlatformUsers() {
    var editor = userQueryService.findByCognitoSub("00000000-0000-0000-0000-000000000002").orElseThrow();

    assertThat(editor.companyId()).isEqualTo(KTHM);
    assertThat(editor.permissionSetCodes()).contains("PURCHASE_STAFF");
    assertThat(userQueryService.findByCognitoSub("00000000-0000-0000-0000-000000000000")).isEmpty();
  }

  private Long approve(Long requestTypeId) {
    requestMapper.insertDraft(KTHM, 2L, null, requestTypeId, "購買連携申請", "購買連携申請内容", 2L, 2L);
    Long requestId = requestMapper.findLastInsertId();
    requestMapper.submitDraftByIdAndCompanyId(requestId, KTHM, 2L, LocalDateTime.now(), 2L);
    requestMapper.approveSubmittedByIdAndCompanyId(requestId, KTHM, 3L);
    return requestId;
  }
}
