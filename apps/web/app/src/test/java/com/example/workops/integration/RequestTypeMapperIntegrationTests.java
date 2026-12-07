package com.example.workops.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.workops.request.type.form.RequestTypeSearchForm;
import com.example.workops.request.type.mapper.RequestTypeMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** 申請種別Mapperの登録・更新・論理削除と会社境界を実DBで確認する。 */
class RequestTypeMapperIntegrationTests extends MapperIntegrationTestBase {

  @Autowired private RequestTypeMapper requestTypeMapper;

  @Test
  void requestTypeMapperHandlesCrudAndCompanyBoundary() {
    requestTypeMapper.insertRequestType(1L, "M8_REQUEST_TYPE", "M8申請種別", 90, true, 3L, 3L);
    Long requestTypeId = requestTypeMapper.findLastInsertId();

    assertThat(requestTypeMapper.existsCodeByCompanyId(1L, "M8_REQUEST_TYPE")).isTrue();
    assertThat(requestTypeMapper.existsCodeByCompanyId(2L, "M8_REQUEST_TYPE")).isFalse();
    assertThat(requestTypeMapper.findActiveByIdAndCompanyId(requestTypeId, 1L)).isPresent();
    assertThat(requestTypeMapper.findActiveByIdAndCompanyId(requestTypeId, 2L)).isEmpty();

    int otherCompanyUpdated =
        requestTypeMapper.updateActiveByIdAndCompanyId(requestTypeId, 2L, "他社更新", 91, false, 3L);
    int updated =
        requestTypeMapper.updateActiveByIdAndCompanyId(requestTypeId, 1L, "M8申請種別更新", 91, false, 3L);

    assertThat(otherCompanyUpdated).isZero();
    assertThat(updated).isEqualTo(1);

    requestTypeMapper.logicalDeleteActiveByIdAndCompanyId(requestTypeId, 1L, 3L);

    assertThat(requestTypeMapper.findActiveByIdAndCompanyId(requestTypeId, 1L)).isEmpty();
    assertThat(requestTypeMapper.findDeletedByIdAndCompanyId(requestTypeId, 1L)).isPresent();
    assertThat(
            requestTypeMapper.findListByCompanyIdAndSearchForm(
                1L, new RequestTypeSearchForm(false)))
        .noneSatisfy(item -> assertThat(item.id()).isEqualTo(requestTypeId));
    assertThat(
            requestTypeMapper.findListByCompanyIdAndSearchForm(
                1L, new RequestTypeSearchForm(true)))
        .anySatisfy(item -> assertThat(item.id()).isEqualTo(requestTypeId));
    assertThat(requestTypeMapper.existsCodeByCompanyId(1L, "M8_REQUEST_TYPE")).isTrue();

    requestTypeMapper.restoreDeletedByIdAndCompanyId(requestTypeId, 1L, 3L);

    assertThat(requestTypeMapper.findActiveByIdAndCompanyId(requestTypeId, 1L)).isPresent();
  }
}
