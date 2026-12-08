package com.example.workops.common.security.mapper;

/** users と権限セットをまとめて取得するためのMyBatis行オブジェクト。 */
public record UserAccountRow(
    Long userId, String username, String displayName, String email, String actorType, Long companyId) {}
