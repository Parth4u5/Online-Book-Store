package com.bookstore.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Provides a lazily initialized HikariCP DataSource configured from
 * environment variables (DB_URL, DB_USER, DB_PASSWORD) with db.properties fallback.
 */
public final class DataSourceConfig {

    private static final Logger log = LoggerFactory.getLogger(DataSourceConfig.class);
    private static volatile DataSource dataSource;

    private DataSourceConfig() {
    }

    public static DataSource getDataSource() {
        if (dataSource == null) {
            synchronized (DataSourceConfig.class) {
                if (dataSource == null) {
                    dataSource = createHikariDataSource();
                }
            }
        }
        return dataSource;
    }

    /**
     * Allows tests to inject an in-memory DataSource (e.g., H2).
     */
    public static synchronized void setDataSource(DataSource customDataSource) {
        dataSource = customDataSource;
    }

    public static synchronized void close() {
        if (dataSource instanceof HikariDataSource) {
            ((HikariDataSource) dataSource).close();
        }
        dataSource = null;
    }

    private static DataSource createHikariDataSource() {
        Properties props = loadProperties();
        String url = resolveSetting("DB_URL", props.getProperty("db.url"));
        String user = resolveSetting("DB_USER", props.getProperty("db.user"));
        String password = resolveSetting("DB_PASSWORD", props.getProperty("db.password"));
        int maxPoolSize = Integer.parseInt(props.getProperty("db.pool.maxSize", "10"));

        if (url == null || url.isBlank()) {
            throw new IllegalStateException(
                    "Database URL is not configured. Set DB_URL env var or src/main/resources/db.properties.");
        }

        HikariConfig config = new HikariConfig();
        // Explicit driver class: DriverManager SPI lookup cannot see WEB-INF/lib jars under Tomcat.
        config.setDriverClassName("com.mysql.cj.jdbc.Driver");
        config.setJdbcUrl(url);
        config.setUsername(user);
        config.setPassword(password);
        config.setMaximumPoolSize(maxPoolSize);
        config.setPoolName("OnlineBookstorePool");

        log.info("Initializing HikariCP pool for URL: {}", url);
        return new HikariDataSource(config);
    }

    private static Properties loadProperties() {
        Properties props = new Properties();
        try (InputStream in = DataSourceConfig.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException e) {
            log.warn("Could not read db.properties; relying on environment variables.", e);
        }
        return props;
    }

    private static String resolveSetting(String envKey, String fallback) {
        String envVal = System.getenv(envKey);
        return (envVal != null && !envVal.isBlank()) ? envVal : fallback;
    }
}
