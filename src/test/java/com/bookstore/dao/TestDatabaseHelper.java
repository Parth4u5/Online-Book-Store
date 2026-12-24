package com.bookstore.dao;

import org.h2.jdbcx.JdbcDataSource;

import javax.sql.DataSource;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.stream.Collectors;

/**
 * Creates an in-memory H2 DataSource in MySQL compatibility mode for DAO tests.
 */
final class TestDatabaseHelper {

    private TestDatabaseHelper() {
    }

    static DataSource createAndInitDataSource(String dbName) throws SQLException, IOException {
        JdbcDataSource ds = new JdbcDataSource();
        ds.setURL("jdbc:h2:mem:" + dbName + ";MODE=MySQL;DB_CLOSE_DELAY=-1");
        ds.setUser("sa");
        ds.setPassword("");

        String schemaSql = loadResource("test-schema.sql");
        try (Connection conn = ds.getConnection();
             Statement stmt = conn.createStatement()) {
            for (String statement : schemaSql.split(";")) {
                String trimmed = statement.trim();
                if (!trimmed.isEmpty()) {
                    stmt.execute(trimmed);
                }
            }
        }
        return ds;
    }

    private static String loadResource(String name) throws IOException {
        try (InputStream in = TestDatabaseHelper.class.getClassLoader().getResourceAsStream(name)) {
            if (in == null) {
                throw new IOException("Test resource not found: " + name);
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                return reader.lines().collect(Collectors.joining("\n"));
            }
        }
    }
}
