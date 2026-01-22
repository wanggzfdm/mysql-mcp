package com.mcp.mysql.application.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Map;

/**
 * 查询请求 DTO
 * Application Layer
 */
public class QueryRequest {

    @JsonProperty("sql")
    private String sql;

    @JsonProperty("params")
    private Map<String, Object> params;

    @JsonProperty("limit")
    private Integer limit = 100;

    public String getSql() {
        return sql;
    }

    public void setSql(String sql) {
        this.sql = sql;
    }

    public Map<String, Object> getParams() {
        return params;
    }

    public void setParams(Map<String, Object> params) {
        this.params = params;
    }

    public Integer getLimit() {
        return limit;
    }

    public void setLimit(Integer limit) {
        this.limit = limit;
    }
}
