package com.mcp.mysql.infrastructure.audit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 审计日志记录器
 * Infrastructure Layer
 */
@Component
public class AuditLogger {

    private static final Logger log = LoggerFactory.getLogger(AuditLogger.class);

    public void logQuery(AuditLog auditLog) {
        if (auditLog.isSuccess()) {
            log.info("Query executed successfully - SQL: {}, Rows: {}, Time: {}ms",
                    maskSensitiveSql(auditLog.getSql()),
                    auditLog.getRowCount(),
                    auditLog.getExecutionTimeMs());
        } else {
            log.error("Query failed - SQL: {}, Error: {}",
                    maskSensitiveSql(auditLog.getSql()),
                    auditLog.getErrorMessage());
        }
    }

    private String maskSensitiveSql(String sql) {
        if (sql == null) {
            return "";
        }
        if (sql.length() > 100) {
            return sql.substring(0, 100) + "...";
        }
        return sql;
    }
}
