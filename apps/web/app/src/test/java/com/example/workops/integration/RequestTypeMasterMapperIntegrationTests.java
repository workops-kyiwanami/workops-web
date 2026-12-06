package com.example.workops.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.workops.request.type.form.RequestTypeMasterSearchForm;
import com.example.workops.request.type.mapper.RequestTypeMasterMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** 申請種別Mapperの登録・更新・論理削除と会社境界を実DBで確認する。 */
class RequestTypeMasterMapperIntegrationTests extends MapperIntegrationTestBase {

  @Autowired private RequestTypeMasterMapper requestTypeMasterMapper;

  @Test
  void requestTypeMasterMapperHandlesCrudAndCompanyBoundary() {
    requestTypeMasterMapper.insertRequestType(1L, "M8_REQUEST_TYPE", "M8申請種別", 90, 3L, 3L);
    Long requestTypeId = requestTypeMasterMapper.findLastInsertId();

    assertThat(requestTypeMasterMapper.existsCodeByCompanyId(1L, "M8_REQUEST_TYPE")).isTrue();
    assertThat(requestTypeMasterMapper.existsCodeByCompanyId(2L, "M8_REQUEST_TYPE")).isFalse();
    assertThat(requestTypeMasterMapper.findActiveByIdAndCompanyId(requestTypeId, 1L)).isPresent();
    assertThat(requestTypeMasterMapper.findActiveByIdAndCompanyId(requestTypeId, 2L)).isEmpty();

    int otherCompanyUpdated =
        requestTypeMasterMapper.updateActiveByIdAndCompanyId(requestTypeId, 2L, "他社更新", 91, 3L);
    int updated =
        requestTypeMasterMapper.updateActiveByIdAndCompanyId(requestTypeId, 1L, "M8申請種別更新", 91, 3L);

    assertThat(otherCompanyUpdated).isZero();
    assertThat(updated).isEqualTo(1);

    requestTypeMasterMapper.logicalDeleteActiveByIdAndCompanyId(requestTypeId, 1L, 3L);

    assertThat(requestTypeMasterMapper.findActiveByIdAndCompanyId(requestTypeId, 1L)).isEmpty();
    assertThat(requestTypeMasterMapper.findDeletedByIdAndCompanyId(requestTypeId, 1L)).isPresent();
    assertThat(
            requestTypeMasterMapper.findListByCompanyIdAndSearchForm(
                1L, new RequestTypeMasterSearchForm(false)))
        .noneSatisfy(item -> assertThat(item.id()).isEqualTo(requestTypeId));
    assertThat(
            requestTypeMasterMapper.findListByCompanyIdAndSearchForm(
                1L, new RequestTypeMasterSearchForm(true)))
        .anySatisfy(item -> assertThat(item.id()).isEqualTo(requestTypeId));
    assertThat(requestTypeMasterMapper.existsCodeByCompanyId(1L, "M8_REQUEST_TYPE")).isTrue();

    requestTypeMasterMapper.restoreDeletedByIdAndCompanyId(requestTypeId, 1L, 3L);

    assertThat(requestTypeMasterMapper.findActiveByIdAndCompanyId(requestTypeId, 1L)).isPresent();
  }
}
