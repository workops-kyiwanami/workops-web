package com.example.workops.api.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;

/**
 * Cognito のクライアントクレデンシャルで得たアクセストークンを検証する。
 *
 * <p>トークンのスコープは {@code SCOPE_workops-api/<スコープ>} の権限になり、各 API の {@code @PreAuthorize} で確かめる。
 * local 起動ではトークンを確かめず、全スコープを持つ呼び出しとして扱う。
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class ApiSecurityConfig {

  @Bean
  @Profile("!local")
  SecurityFilterChain apiSecurityFilterChain(HttpSecurity http) throws Exception {
    http.authorizeHttpRequests(
            authorize ->
                authorize
                    // ALB health checks have no token.
                    .requestMatchers("/actuator/health")
                    .permitAll()
                    .anyRequest()
                    .authenticated())
        .oauth2ResourceServer(resourceServer -> resourceServer.jwt(jwt -> {}))
        .sessionManagement(
            session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .csrf(AbstractHttpConfigurer::disable);
    return http.build();
  }

  @Bean
  @Profile("local")
  SecurityFilterChain localApiSecurityFilterChain(HttpSecurity http) throws Exception {
    http.addFilterBefore(new LocalApiAuthenticationFilter(), AnonymousAuthenticationFilter.class)
        .authorizeHttpRequests(authorize -> authorize.anyRequest().permitAll())
        .sessionManagement(
            session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .csrf(AbstractHttpConfigurer::disable);
    return http.build();
  }
}
