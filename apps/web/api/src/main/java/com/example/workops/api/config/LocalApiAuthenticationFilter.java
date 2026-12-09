package com.example.workops.api.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.stream.Stream;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * local profileで、トークンを確かめずに、全スコープを持つ購買 api からの呼び出しとして扱うFilter。
 *
 * <p>Beanにするとサーブレットのフィルターにも登録されるため、{@link ApiSecurityConfig} の中で作る。
 */
class LocalApiAuthenticationFilter extends OncePerRequestFilter {

  private static final List<SimpleGrantedAuthority> AUTHORITIES =
      Stream.of("requests.read", "requests.purchase-status", "assets.intake", "users.read")
          .map(scope -> new SimpleGrantedAuthority("SCOPE_workops-api/" + scope))
          .toList();

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    if (SecurityContextHolder.getContext().getAuthentication() == null) {
      SecurityContextHolder.getContext()
          .setAuthentication(
              UsernamePasswordAuthenticationToken.authenticated("local-purchase-api", null, AUTHORITIES));
    }

    filterChain.doFilter(request, response);
  }
}
