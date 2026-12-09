package com.example.workops.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.workops.asset.mapper.AssetMapper;
import com.example.workops.asset.service.AssetQueryService;
import com.example.workops.request.mapper.RequestMapper;
import com.example.workops.request.model.RequestDetail;
import com.example.workops.request.type.mapper.RequestTypeMapper;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** 申請Mapperの主要検索、更新、会社境界、論理削除済み参照先の扱いを実DBで確認する。 */
class RequestMapperIntegrationTests extends MapperIntegrationTestBase {

  @Autowired private RequestMapper requestMapper;

  @Autowired private AssetMapper assetMapper;

  @Autowired private AssetQueryService assetQueryService;

  @Autowired private RequestTypeMapper requestTypeMapper;

  @Test
  void requestMapperCreatesFindsAndSubmitsRequestInsideCompanyBoundary() {
    Long assetId = createAsset("KTHM-M8-REQ-ASSET");
    requestMapper.insertDraft(1L, 2L, assetId, 1L, "M8申請", "M8申請内容", 2L, 2L);
    Long requestId = requestMapper.findLastInsertId();

    assertThat(requestMapper.findListByCompanyId(1L))
        .anySatisfy(
            item -> {
              assertThat(item.id()).isEqualTo(requestId);
              assertThat(item.assetId()).isEqualTo(assetId);
              assertThat(item.requestTypeCode()).isEqualTo("EQUIPMENT_PURCHASE");
              assertThat(item.statusCode()).isEqualTo("DRAFT");
            });
    assertThat(requestMapper.findListByCompanyId(2L))
        .noneSatisfy(item -> assertThat(item.id()).isEqualTo(requestId));

    RequestDetail detail = requestMapper.findDetailByIdAndCompanyId(requestId, 1L).orElseThrow();
    assertThat(detail.title()).isEqualTo("M8申請");
    assertThat(requestMapper.findDetailByIdAndCompanyId(requestId, 2L)).isEmpty();

    int otherCompanyUpdated =
        requestMapper.submitDraftByIdAndCompanyId(requestId, 2L, 2L, LocalDateTime.now(), 2L);
    int updated =
        requestMapper.submitDraftByIdAndCompanyId(requestId, 1L, 2L, LocalDateTime.now(), 2L);

    assertThat(otherCompanyUpdated).isZero();
    assertThat(updated).isEqualTo(1);
    assertThat(requestMapper.findDetailByIdAndCompanyId(requestId, 1L).orElseThrow().statusCode())
        .isEqualTo("SUBMITTED");
  }

  @Test
  void remandedRequestKeepsReason() {
    requestMapper.insertDraft(1L, 2L, null, 1L, "差戻し申請", "内容", 2L, 2L);
    Long requestId = requestMapper.findLastInsertId();
    requestMapper.submitDraftByIdAndCompanyId(requestId, 1L, 2L, LocalDateTime.now(), 2L);
    requestMapper.remandSubmittedByIdAndCompanyId(requestId, 1L, "数量を直してください", 3L);

    // 一覧は、下書きに戻った申請の差戻しの理由を持つ。
    assertThat(requestMapper.findListByCompanyId(1L))
        .anySatisfy(
            item -> {
              assertThat(item.id()).isEqualTo(requestId);
              assertThat(item.statusCode()).isEqualTo("DRAFT");
              assertThat(item.reviewComment()).isEqualTo("数量を直してください");
            });
  }

  @Test
  void requestMapperShowsParentRequestWhenLinkedAssetIsDeletedAndExcludesItFromOptions() {
    Long assetId = createAsset("KTHM-M8-DELETED-ASSET");
    requestMapper.insertDraft(1L, 2L, assetId, 1L, "削除済み資産参照申請", "削除済み資産参照申請内容", 2L, 2L);
    Long requestId = requestMapper.findLastInsertId();

    assetMapper.logicalDeleteAssetByIdAndCompanyId(assetId, 1L, 3L);

    RequestDetail detail = requestMapper.findDetailByIdAndCompanyId(requestId, 1L).orElseThrow();
    assertThat(detail.assetId()).isEqualTo(assetId);
    assertThat(assetQueryService.findAssetOptionsByIds(1L, List.of(assetId)).get(assetId).deleted()).isTrue();
    assertThat(assetQueryService.findAssetOptionsByIds(2L, List.of(assetId))).isEmpty();
    assertThat(assetQueryService.findAssetOptions(1L))
        .noneSatisfy(option -> assertThat(option.id()).isEqualTo(assetId));
    assertThat(assetQueryService.existsSelectableAsset(assetId, 1L)).isFalse();
  }

  @Test
  void requestMapperShowsParentRequestWhenRequestTypeIsDeletedAndExcludesItFromOptions() {
    requestMapper.insertDraft(1L, 2L, null, 2L, "削除済み申請種別参照申請", "削除済み申請種別参照申請内容", 2L, 2L);
    Long requestId = requestMapper.findLastInsertId();

    requestTypeMapper.logicalDeleteActiveByIdAndCompanyId(2L, 1L, 3L);

    RequestDetail detail = requestMapper.findDetailByIdAndCompanyId(requestId, 1L).orElseThrow();
    assertThat(detail.requestTypeId()).isEqualTo(2L);
    assertThat(detail.requestTypeIsDeleted()).isTrue();
    assertThat(requestMapper.findRequestTypeOptionsByCompanyId(1L))
        .noneSatisfy(option -> assertThat(option.id()).isEqualTo(2L));
    assertThat(requestMapper.existsRequestTypeByIdAndCompanyId(2L, 1L)).isFalse();
  }

  private Long createAsset(String code) {
    assetMapper.insertAsset(1L, 1L, 2L, code, "M8申請紐づけ資産", "AVAILABLE", null, 2L, 2L);
    return assetMapper.findLastInsertId();
  }
}
