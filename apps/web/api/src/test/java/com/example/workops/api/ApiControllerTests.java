package com.example.workops.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.workops.admin.user.model.UserCopy;
import com.example.workops.admin.user.service.UserQueryService;
import com.example.workops.api.asset.AssetIntakeApiController;
import com.example.workops.api.config.ApiSecurityConfig;
import com.example.workops.api.request.PurchaseRequestApiController;
import com.example.workops.api.user.UserApiController;
import com.example.workops.asset.intake.service.AssetIntakeCommandService;
import com.example.workops.asset.model.AssetOption;
import com.example.workops.request.purchase.model.PurchaseRequest;
import com.example.workops.request.purchase.model.PurchaseRequestDetail;
import com.example.workops.request.purchase.service.RequestPurchaseService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.web.server.ResponseStatusException;

/** workops-api の4本が、スコープと会社の境界を守ることを確かめる。 */
@WebMvcTest(
    controllers = {
      PurchaseRequestApiController.class,
      AssetIntakeApiController.class,
      UserApiController.class
    })
@Import(ApiSecurityConfig.class)
class ApiControllerTests {

  private static final String SUB = "00000000-0000-0000-0000-000000000002";

  @Autowired private MockMvc mockMvc;

  @MockitoBean private JwtDecoder jwtDecoder;

  @MockitoBean private RequestPurchaseService requestPurchaseService;

  @MockitoBean private AssetIntakeCommandService assetIntakeCommandService;

  @MockitoBean private UserQueryService userQueryService;

  @Test
  void requestWithoutTokenIsUnauthorized() throws Exception {
    mockMvc.perform(get("/api/companies/1/requests/10")).andExpect(status().isUnauthorized());
  }

  @Test
  void requestWithOtherScopeIsForbidden() throws Exception {
    mockMvc
        .perform(get("/api/companies/1/requests/10").with(scope("users.read")))
        .andExpect(status().isForbidden());
  }

  @Test
  void requestDetailIsReturnedWithReadScope() throws Exception {
    when(requestPurchaseService.findPurchaseRequest(1L, 10L))
        .thenReturn(
            Optional.of(
                new PurchaseRequest(
                    new PurchaseRequestDetail(
                        10L,
                        1L,
                        "ノートPC購入",
                        "営業部で使う",
                        "北浜 編集者",
                        "備品購入申請",
                        LocalDateTime.of(2026, 12, 1, 10, 0),
                        5L,
                        "AWAITING_ARRANGEMENT"),
                    new AssetOption(5L, "KTHM-PC-001", "旧ノートPC", false))));

    mockMvc
        .perform(get("/api/companies/1/requests/10").with(scope("requests.read")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.title").value("ノートPC購入"))
        .andExpect(jsonPath("$.purchaseStatusCode").value("AWAITING_ARRANGEMENT"))
        .andExpect(jsonPath("$.relatedAsset.code").value("KTHM-PC-001"));
  }

  @Test
  void requestOfOtherCompanyIsNotFound() throws Exception {
    when(requestPurchaseService.findPurchaseRequest(2L, 10L)).thenReturn(Optional.empty());

    mockMvc
        .perform(get("/api/companies/2/requests/10").with(scope("requests.read")))
        .andExpect(status().isNotFound());
  }

  @Test
  void purchaseStatusIsUpdatedWithPurchaseStatusScope() throws Exception {
    mockMvc
        .perform(
            put("/api/companies/1/requests/10/purchase-status")
                .with(scope("requests.purchase-status"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"purchaseStatusCode\":\"ORDERED\"}"))
        .andExpect(status().isNoContent());

    verify(requestPurchaseService).updatePurchaseStatus(1L, 10L, "ORDERED");
  }

  @Test
  void purchaseStatusOfOtherCompanyIsNotFound() throws Exception {
    org.mockito.Mockito.doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND))
        .when(requestPurchaseService)
        .updatePurchaseStatus(2L, 10L, "ORDERED");

    mockMvc
        .perform(
            put("/api/companies/2/requests/10/purchase-status")
                .with(scope("requests.purchase-status"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"purchaseStatusCode\":\"ORDERED\"}"))
        .andExpect(status().isNotFound());
  }

  @Test
  void assetIntakeIsRegisteredWhenRequestBelongsToCompany() throws Exception {
    when(requestPurchaseService.findPurchaseRequest(1L, 10L))
        .thenReturn(Optional.of(new PurchaseRequest(null, null)));
    when(assetIntakeCommandService.register(eq(1L), any())).thenReturn(77L);

    mockMvc
        .perform(
            post("/api/companies/1/asset-intakes")
                .with(scope("assets.intake"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"itemName\":\"ノートPC\",\"quantity\":2,\"requestId\":10,"
                        + "\"purchaseOrderId\":501,\"receiptId\":9001}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(77));
  }

  @Test
  void assetIntakeForRequestOfOtherCompanyIsNotFound() throws Exception {
    when(requestPurchaseService.findPurchaseRequest(2L, 10L)).thenReturn(Optional.empty());

    mockMvc
        .perform(
            post("/api/companies/2/asset-intakes")
                .with(scope("assets.intake"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"itemName\":\"ノートPC\",\"quantity\":2,\"requestId\":10,"
                        + "\"purchaseOrderId\":501,\"receiptId\":9001}"))
        .andExpect(status().isNotFound());

    verify(assetIntakeCommandService, never()).register(any(), any());
  }

  @Test
  void userCopyIsReturnedWithUsersReadScope() throws Exception {
    when(userQueryService.findByCognitoSub(SUB))
        .thenReturn(
            Optional.of(
                new UserCopy(SUB, 1L, "北浜 編集者", "kthm-editor@example.local", List.of("PURCHASE_STAFF"))));

    mockMvc
        .perform(get("/api/users/by-sub/" + SUB).with(scope("users.read")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.companyId").value(1))
        .andExpect(jsonPath("$.permissionSetCodes[0]").value("PURCHASE_STAFF"));
  }

  private static RequestPostProcessor scope(String scope) {
    return jwt().authorities(new SimpleGrantedAuthority("SCOPE_workops-api/" + scope));
  }
}
