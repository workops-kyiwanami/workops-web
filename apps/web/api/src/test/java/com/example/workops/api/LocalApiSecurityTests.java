package com.example.workops.api;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.workops.admin.user.model.UserCopy;
import com.example.workops.admin.user.service.UserQueryService;
import com.example.workops.api.config.ApiSecurityConfig;
import com.example.workops.api.user.UserApiController;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** local 起動では、トークンなしでもスコープで守る API を呼べることを確かめる。 */
@WebMvcTest(controllers = UserApiController.class)
@Import(ApiSecurityConfig.class)
@ActiveProfiles("local")
class LocalApiSecurityTests {

  private static final String SUB = "00000000-0000-0000-0000-000000000003";

  @Autowired private MockMvc mockMvc;

  @MockitoBean private UserQueryService userQueryService;

  @Test
  void userCopyIsReturnedWithoutToken() throws Exception {
    when(userQueryService.findByCognitoSub(SUB))
        .thenReturn(
            Optional.of(
                new UserCopy(SUB, 1L, "北浜 管理者", "kthm-manager@example.local", List.of("PURCHASE_MANAGER"))));

    mockMvc
        .perform(get("/api/users/by-sub/" + SUB))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.permissionSetCodes[0]").value("PURCHASE_MANAGER"));
  }
}
