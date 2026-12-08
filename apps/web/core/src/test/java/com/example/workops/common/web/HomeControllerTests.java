package com.example.workops.common.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.example.workops.common.security.CurrentUserProvider;
import com.example.workops.common.security.LoginUserContext;
import com.example.workops.common.security.PermissionSetContext;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;

class HomeControllerTests {

  private final CurrentUserProvider currentUserProvider = mock(CurrentUserProvider.class);
  private final HomeController homeController = new HomeController(currentUserProvider);

  @Test
  void indexRendersTopWithLeadText() {
    when(currentUserProvider.requireCurrentUser()).thenReturn(user("REQUEST_VIEWER"));
    Model model = new ExtendedModelMap();

    String view = homeController.index(model);

    assertThat(view).isEqualTo("index");
    assertThat(model.asMap())
        .containsEntry("homeLeadText", "申請管理と資産管理の日常業務を一つの画面から始められます。");
  }

  @Test
  void missingLoginUserContextIsRejected() {
    when(currentUserProvider.requireCurrentUser()).thenThrow(new AccessDeniedException("denied"));

    assertThatThrownBy(() -> homeController.index(new ExtendedModelMap()))
        .isInstanceOf(AccessDeniedException.class);
  }

  private LoginUserContext user(String... permissionCodes) {
    Long companyId = 1L;
    String actorType = "TENANT";
    if (List.of(permissionCodes).contains("PLATFORM_ADMIN")) {
      companyId = null;
      actorType = "PLATFORM";
    }
    return new LoginUserContext(
        10L,
        "user",
        "user",
        "user@example.com",
        actorType,
        companyId,
        Arrays.stream(permissionCodes).map(code -> new PermissionSetContext(code, code)).toList());
  }
}
