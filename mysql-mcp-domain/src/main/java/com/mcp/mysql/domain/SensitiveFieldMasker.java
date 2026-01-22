package com.mcp.mysql.domain;

import java.util.Set;

/**
 * 敏感字段脱敏器
 * Domain Layer - 无外部依赖
 */
public class SensitiveFieldMasker {

    private static final String MASK = "****";
    private static final Set<String> SENSITIVE_PATTERNS = Set.of(
            "password", "passwd", "pwd",
            "secret", "token", "api_key",
            "apikey", "access_token", "refresh_token",
            "private_key", "auth", "credential",
            "ssn", "social_security",
            "credit_card", "card_number",
            "id_card", "identity_card"
    );

    private final boolean enabled;

    public SensitiveFieldMasker(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isSensitiveField(String fieldName) {
        if (!enabled || fieldName == null || fieldName.isBlank()) {
            return false;
        }
        String lowerField = fieldName.toLowerCase();
        return SENSITIVE_PATTERNS.stream()
                .anyMatch(pattern -> lowerField.contains(pattern));
    }

    public String mask(Object value) {
        if (!enabled || value == null) {
            return value == null ? null : value.toString();
        }
        return MASK;
    }
}
