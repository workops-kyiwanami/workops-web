package com.example.workops.api.user;

import com.example.workops.admin.user.model.UserCopy;
import com.example.workops.admin.user.service.UserQueryService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** 他のアプリがログイン時に利用者の写しを取るAPI。 */
@RestController
public class UserApiController {

  private final UserQueryService userQueryService;

  public UserApiController(UserQueryService userQueryService) {
    this.userQueryService = userQueryService;
  }

  @GetMapping("/api/users/by-sub/{sub}")
  @PreAuthorize("hasAuthority('SCOPE_workops-api/users.read')")
  public UserCopy findBySub(@PathVariable String sub) {
    return userQueryService
        .findByCognitoSub(sub)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "利用者が見つかりません。"));
  }
}
