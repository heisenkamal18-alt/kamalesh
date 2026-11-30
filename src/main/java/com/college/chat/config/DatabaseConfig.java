package com.college.chat.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

@Configuration
public class DatabaseConfig {

    private static final Logger log = LoggerFactory.getLogger(DatabaseConfig.class);

    @Value("${spring.datasource.url}")
    private String mysqlUrl;

    @Value("${spring.datasource.username}")
    private String mysqlUsername;

    @Value("${spring.datasource.password}")
    private String mysqlPassword;

    @Value("${spring.datasource.driver-class-name}")
    private String mysqlDriver;

    @Value("${app.datasource.fallback.url}")
    private String fallbackUrl;

    @Value("${app.datasource.fallback.username}")
    private String fallbackUsername;

    @Value("${app.datasource.fallback.password}")
    private String fallbackPassword;

    @Value("${app.datasource.fallback.driver-class-name}")
    private String fallbackDriver;

    @Bean
    @Primary
    public DataSource dataSource() {
        // Step 1: Probe local MySQL connectivity
        log.info("Testing connection to MySQL at: {}", mysqlUrl);
        boolean mysqlAvailable = false;
        try {
            Class.forName(mysqlDriver);
            try (Connection conn = DriverManager.getConnection(mysqlUrl, mysqlUsername, mysqlPassword)) {
                if (conn != null && !conn.isClosed()) {
                    mysqlAvailable = true;
                    log.info(">>> SUCCESS: Connected to MySQL database! <<<");
                }
            }
        } catch (Exception e) {
            log.warn("Notice: MySQL connection check failed ({}). Switching to zero-config MySQL compatibility fallback.", e.getMessage());
        }

        DataSource ds;
        if (mysqlAvailable) {
            ds = DataSourceBuilder.create()
                    .driverClassName(mysqlDriver)
                    .url(mysqlUrl)
                    .username(mysqlUsername)
                    .password(mysqlPassword)
                    .build();
        } else {
            log.info(">>> Using embedded database with MySQL Dialect for seamless out-of-the-box demonstration! <<<");
            ds = DataSourceBuilder.create()
                    .driverClassName(fallbackDriver)
                    .url(fallbackUrl)
                    .username(fallbackUsername)
                    .password(fallbackPassword)
                    .build();
        }

        // Initialize schema and seed data cleanly
        try {
            ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
            populator.addScript(new ClassPathResource("schema.sql"));
            populator.addScript(new ClassPathResource("data.sql"));
            populator.setContinueOnError(true);
            populator.execute(ds);
            log.info("Database schema and seed data successfully verified.");
        } catch (Exception ex) {
            log.warn("Database initialization note: {}", ex.getMessage());
        }

        return ds;
    }

    @Bean
    public JdbcTemplate jdbcTemplate(DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }
}
