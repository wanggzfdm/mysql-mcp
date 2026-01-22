package com.mcp.mysql.app;

import com.mcp.mysql.domain.AllowedTableRegistry;
import com.mcp.mysql.domain.QueryPolicy;
import com.mcp.mysql.domain.SensitiveFieldMasker;
import com.mcp.mysql.domain.SqlValidator;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Set;

/**
 * Domain 层配置
 * App Layer - 组装 Domain 对象
 */
@Configuration
public class DomainConfig {

    @Bean
    @ConfigurationProperties(prefix = "mcp.query.policy")
    public QueryPolicy queryPolicy() {
        return QueryPolicy.builder()
                .maxRows(500)
                .maxExecutionTimeMs(3000)
                .enableSensitiveMasking(true)
                .build();
    }

    @Bean
    @ConfigurationProperties(prefix = "mcp.query.allowed-tables")
    public AllowedTableRegistry allowedTableRegistry() {
        return new AllowedTableRegistry(Set.of());
    }

    @Bean
    public SqlValidator sqlValidator(AllowedTableRegistry tableRegistry) {
        return new SqlValidator(tableRegistry);
    }

    @Bean
    public SensitiveFieldMasker sensitiveFieldMasker(QueryPolicy queryPolicy) {
        return new SensitiveFieldMasker(queryPolicy.isEnableSensitiveMasking());
    }
}
