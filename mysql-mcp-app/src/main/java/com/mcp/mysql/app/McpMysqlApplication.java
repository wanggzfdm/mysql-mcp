package com.mcp.mysql.app;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * MCP MySQL Server 主启动类
 * App Layer
 */
@SpringBootApplication(scanBasePackages = "com.mcp.mysql")
public class McpMysqlApplication {

    public static void main(String[] args) {
        ConfigurableApplicationContext context = SpringApplication.run(McpMysqlApplication.class, args);

        // MCP Server 通过 stdio transport 自动启动
        // 保持应用运行以接收 MCP 客户端请求
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            context.close();
        }));
    }
}
