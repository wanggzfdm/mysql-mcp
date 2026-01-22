package com.mcp.mysql.application.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.Map;

/**
 * 查询响应 DTO
 * Application Layer
 */
public class QueryResponse {

    @JsonProperty("columns")
    private List<String> columns;

    @JsonProperty("rows")
    private List<Map<String, Object>> rows;

    @JsonProperty("rowCount")
    private int rowCount;

    @JsonProperty("executionTimeMs")
    private long executionTimeMs;

    public static Builder builder() {
        return new Builder();
    }

    public List<String> getColumns() {
        return columns;
    }

    public void setColumns(List<String> columns) {
        this.columns = columns;
    }

    public List<Map<String, Object>> getRows() {
        return rows;
    }

    public void setRows(List<Map<String, Object>> rows) {
        this.rows = rows;
    }

    public int getRowCount() {
        return rowCount;
    }

    public void setRowCount(int rowCount) {
        this.rowCount = rowCount;
    }

    public long getExecutionTimeMs() {
        return executionTimeMs;
    }

    public void setExecutionTimeMs(long executionTimeMs) {
        this.executionTimeMs = executionTimeMs;
    }

    public static class Builder {
        private final QueryResponse response = new QueryResponse();

        public Builder columns(List<String> columns) {
            response.columns = columns;
            return this;
        }

        public Builder rows(List<Map<String, Object>> rows) {
            response.rows = rows;
            return this;
        }

        public Builder rowCount(int rowCount) {
            response.rowCount = rowCount;
            return this;
        }

        public Builder executionTimeMs(long executionTimeMs) {
            response.executionTimeMs = executionTimeMs;
            return this;
        }

        public QueryResponse build() {
            return response;
        }
    }
}
