package com.practice.demo.config;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("dev")
public class DbConnectionLogger implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DbConnectionLogger.class);

    private final DataSource dataSource;

    public DbConnectionLogger(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(String... args) throws Exception {
        // HikariCP DataSource andar se PostgreSQL JDBC driver se connection deta hai
        try (Connection connection = dataSource.getConnection()) {
            DatabaseMetaData meta = connection.getMetaData();
            log.info("JDBC connected -> url={}, db={} {}",
                    meta.getURL(), meta.getDatabaseProductName(), meta.getDatabaseProductVersion());
        }
    }
}