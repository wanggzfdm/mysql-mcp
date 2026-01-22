package com.mcp.mysql.domain;

/**
 * 查询策略配置
 * Domain Layer - 无外部依赖
 */
public class QueryPolicy {

    private final int maxRows;
    private final int maxExecutionTimeMs;
    private final boolean enableSensitiveMasking;

    private QueryPolicy(Builder builder) {
        this.maxRows = builder.maxRows;
        this.maxExecutionTimeMs = builder.maxExecutionTimeMs;
        this.enableSensitiveMasking = builder.enableSensitiveMasking;
    }

    public int getMaxRows() {
        return maxRows;
    }

    public int getMaxExecutionTimeMs() {
        return maxExecutionTimeMs;
    }

    public boolean isEnableSensitiveMasking() {
        return enableSensitiveMasking;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private int maxRows = 500;
        private int maxExecutionTimeMs = 3000;
        private boolean enableSensitiveMasking = true;

        public Builder maxRows(int maxRows) {
            this.maxRows = maxRows;
            return this;
        }

        public Builder maxExecutionTimeMs(int maxExecutionTimeMs) {
            this.maxExecutionTimeMs = maxExecutionTimeMs;
            return this;
        }

        public Builder enableSensitiveMasking(boolean enableSensitiveMasking) {
            this.enableSensitiveMasking = enableSensitiveMasking;
            return this;
        }

        public QueryPolicy build() {
            return new QueryPolicy(this);
        }
    }
}
