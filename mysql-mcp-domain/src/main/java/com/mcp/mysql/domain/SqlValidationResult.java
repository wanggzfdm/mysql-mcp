package com.mcp.mysql.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * SQL 校验结果
 * Domain Layer - 无外部依赖
 */
public class SqlValidationResult {

    private final boolean valid;
    private final List<String> errors;

    private SqlValidationResult(boolean valid, List<String> errors) {
        this.valid = valid;
        this.errors = Collections.unmodifiableList(errors);
    }

    public static SqlValidationResult valid() {
        return new SqlValidationResult(true, Collections.emptyList());
    }

    public static SqlValidationResult invalid(String error) {
        return new SqlValidationResult(false, Collections.singletonList(error));
    }

    public static SqlValidationResult invalid(List<String> errors) {
        return new SqlValidationResult(false, new ArrayList<>(errors));
    }

    public boolean isValid() {
        return valid;
    }

    public List<String> getErrors() {
        return errors;
    }

    public String getErrorMessage() {
        return errors.isEmpty() ? "Validation failed" : String.join("; ", errors);
    }
}
