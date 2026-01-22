package com.mcp.mysql.domain;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * 允许查询的表白名单注册中心
 * Domain Layer - 无外部依赖
 */
public class AllowedTableRegistry {

    private final Set<String> allowedTables;

    public AllowedTableRegistry(Set<String> allowedTables) {
        if (allowedTables == null || allowedTables.isEmpty()) {
            this.allowedTables = Collections.emptySet();
        } else {
            this.allowedTables = Collections.unmodifiableSet(new HashSet<>(allowedTables));
        }
    }

    public boolean isAllowed(String tableName) {
        if (tableName == null || tableName.isBlank()) {
            return false;
        }
        return allowedTables.contains(tableName.toLowerCase());
    }

    public boolean isWhitelistEnabled() {
        return !allowedTables.isEmpty();
    }

    public Set<String> getAllowedTables() {
        return allowedTables;
    }
}
