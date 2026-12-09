package com.example.workops.common.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * local profileでDB由来ユーザーをSpring Securityの現在ユーザーとして設定するFilter。
 *
 * <p>Beanにするとサーブレットのフィルターにも登録されるため、{@link SecurityConfig} の中で作る。
 */
class LocalAuthenticationFilter extends OncePerRequestFilter {

  private final DbLoginUserContextFactory dbLoginUserContextFactory;
  private final WorkOpsAuthenticationFactory workOpsAuthenticationFactory;
  private final String localCognitoSub;

  LocalAuthenticationFilter(
      DbLoginUserContextFactory dbLoginUserContextFactory,
      WorkOpsAuthenticationFactory workOpsAuthenticationFactory,
      String localCognitoSub) {
    this.dbLoginUserContextFactory = dbLoginUserContextFactory;
    this.workOpsAuthenticationFactory = workOpsAuthenticationFactory;
    this.localCognitoSub = localCognitoSub;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    if (SecurityContextHolder.getContext().getAuthentication() == null) {
      dbLoginUserContextFactory
          .fromCognitoSub(localCognitoSub)
          .map(workOpsAuthenticationFactory::create)
          .ifPresent(
              authentication ->
                  SecurityContextHolder.getContext().setAuthentication(authentication));
    }

    filterChain.doFilter(request, response);
  }
}
