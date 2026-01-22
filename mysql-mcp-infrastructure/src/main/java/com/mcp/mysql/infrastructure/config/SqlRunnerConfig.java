package com.mcp.mysql.infrastructure.config;

import com.baomidou.mybatisplus.core.assist.ISqlRunner;
import com.baomidou.mybatisplus.core.injector.SqlRunnerInjector;
import jakarta.annotation.PostConstruct;
import org.apache.ibatis.session.SqlSessionFactory;
import org.springframework.context.annotation.Configuration;

/**
 * Ensure MyBatis-Plus SqlRunner statements are registered.
 */
@Configuration
public class SqlRunnerConfig {

    private final SqlSessionFactory sqlSessionFactory;

    public SqlRunnerConfig(SqlSessionFactory sqlSessionFactory) {
        this.sqlSessionFactory = sqlSessionFactory;
    }

    @PostConstruct
    public void registerSqlRunnerStatements() {
        org.apache.ibatis.session.Configuration configuration = sqlSessionFactory.getConfiguration();
        if (!configuration.hasStatement(ISqlRunner.SELECT_LIST)) {
            new SqlRunnerInjector().inject(configuration);
        }
    }
}
