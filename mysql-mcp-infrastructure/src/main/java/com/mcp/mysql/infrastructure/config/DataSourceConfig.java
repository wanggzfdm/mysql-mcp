package com.mcp.mysql.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

import javax.sql.DataSource;
import com.zaxxer.hikari.HikariDataSource;

/**
 * 数据源配置
 * Infrastructure Layer
 */
@Configuration
public class DataSourceConfig {

    private final Environment environment;

    public DataSourceConfig(Environment environment) {
        this.environment = environment;
    }

    @Bean
    @ConfigurationProperties(prefix = "mysql.datasource")
    public DataSource mysqlDataSource() {
        DataSource dataSource = DataSourceBuilder.create()
                .type(HikariDataSource.class)
                .build();

        if (dataSource instanceof HikariDataSource hikari) {
            if (hikari.getJdbcUrl() == null || hikari.getJdbcUrl().isBlank()) {
                String url = environment.getProperty("mysql.datasource.url");
                if (url != null && !url.isBlank()) {
                    hikari.setJdbcUrl(url);
                }
            }
        }

        return dataSource;
    }

}
