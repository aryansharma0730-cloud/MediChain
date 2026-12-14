package com.medichain.dao;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

public final class DBConnection {

    private static final String CONFIG_FILE = "config.properties";
    private static final String DEFAULT_HOST = "localhost";
    private static final String DEFAULT_PORT = "3306";
    private static final String DEFAULT_DB = "medichaindb";
    private static final String DEFAULT_URL = String.format(
            "jdbc:mysql://%s:%s/%s?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC",
            DEFAULT_HOST, DEFAULT_PORT, DEFAULT_DB);
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASS = "";

    private static String jdbcUrl;
    private static String username;
    private static String password;
    private static boolean driverLoaded = false;

    static {
        loadConfiguration();

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            driverLoaded = true;
        } catch (ClassNotFoundException e) {

            driverLoaded = false;
        }
    }

    private DBConnection() {}

    private static void loadConfiguration() {
        Properties props = new Properties();
        Path configPath = Path.of(CONFIG_FILE);

        if (Files.exists(configPath)) {
            try (InputStream in = Files.newInputStream(configPath)) {
                props.load(in);
            } catch (IOException ignored) {

            }
        } else {
            try (InputStream in = DBConnection.class.getClassLoader().getResourceAsStream(CONFIG_FILE)) {
                if (in != null) {
                    props.load(in);
                }
            } catch (IOException ignored) {

            }
        }

        String propUrl = props.getProperty("db.url", "").trim();
        String propUser = props.getProperty("db.user", "").trim();
        String propPass = props.getProperty("db.password", "");

        String envUrl = System.getenv("DB_URL");
        if (envUrl != null && !envUrl.trim().isEmpty()) {
            jdbcUrl = envUrl.trim();
        } else if (!propUrl.isEmpty()) {
            jdbcUrl = propUrl;
        } else {
            String host = System.getenv().getOrDefault("DB_HOST", DEFAULT_HOST);
            String port = System.getenv().getOrDefault("DB_PORT", DEFAULT_PORT);
            String db = System.getenv().getOrDefault("DB_NAME", DEFAULT_DB);
            jdbcUrl = String.format("jdbc:mysql://%s:%s/%s?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC",
                    host, port, db);
        }

        String envUser = System.getenv("DB_USER");
        if (envUser != null && !envUser.trim().isEmpty()) {
            username = envUser.trim();
        } else if (!propUser.isEmpty()) {
            username = propUser;
        } else {
            username = DEFAULT_USER;
        }

        String envPass = System.getenv("DB_PASS");
        if (envPass != null) {
            password = envPass;
        } else {
            password = propPass != null ? propPass : DEFAULT_PASS;
        }
    }

    public static Connection getConnection() throws SQLException {
        if (!driverLoaded) {
            try {
                Class.forName("com.mysql.cj.jdbc.Driver");
                driverLoaded = true;
            } catch (ClassNotFoundException e) {
                throw new SQLException("MySQL JDBC Driver 'com.mysql.cj.jdbc.Driver' not found on classpath.", e);
            }
        }
        return DriverManager.getConnection(jdbcUrl, username, password);
    }

    public static boolean ensureDatabaseReady(String sqlFilePath) {
        if (!driverLoaded) {
            try {
                Class.forName("com.mysql.cj.jdbc.Driver");
                driverLoaded = true;
            } catch (ClassNotFoundException e) {
                return false;
            }
        }
        try (Connection conn = DriverManager.getConnection(jdbcUrl, username, password)) {
            return conn != null && !conn.isClosed();
        } catch (SQLException e) {
            if (e.getErrorCode() == 1049 || (e.getMessage() != null && e.getMessage().contains("Unknown database"))) {
                if (initializeSchema(sqlFilePath)) {
                    return isDatabaseAvailable();
                }
            }
            return false;
        }
    }

    public static boolean isDatabaseAvailable() {
        if (!driverLoaded) {
            try {
                Class.forName("com.mysql.cj.jdbc.Driver");
                driverLoaded = true;
            } catch (ClassNotFoundException e) {
                return false;
            }
        }
        try (Connection conn = DriverManager.getConnection(jdbcUrl, username, password)) {
            return conn != null && !conn.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }

    public static String getJdbcUrl() {
        return jdbcUrl;
    }

    public static String getUsername() {
        return username;
    }

    public static boolean isDriverLoaded() {
        return driverLoaded;
    }

    public static void setCredentials(String user, String pass) {
        if (user != null && !user.trim().isEmpty()) {
            username = user.trim();
        }
        password = pass != null ? pass : "";
    }

    public static String testConnectionError() {
        if (!driverLoaded) {
            try {
                Class.forName("com.mysql.cj.jdbc.Driver");
                driverLoaded = true;
            } catch (ClassNotFoundException e) {
                return "MySQL JDBC Driver (com.mysql.cj.jdbc.Driver) not found in classpath.";
            }
        }
        try (Connection conn = DriverManager.getConnection(jdbcUrl, username, password)) {
            return null;
        } catch (SQLException e) {
            return e.getMessage();
        }
    }

    public static boolean initializeSchema(String sqlFilePath) {
        String rootUrl = buildServerRootUrl();
        try {
            Path p = Path.of(sqlFilePath);
            if (!Files.exists(p)) return false;
            String script = Files.readString(p);
            try (Connection conn = DriverManager.getConnection(rootUrl, username, password);
                 Statement stmt = conn.createStatement()) {
                stmt.execute(script);
                return true;
            }
        } catch (Exception e) {
            return false;
        }
    }

    private static String buildServerRootUrl() {
        if (jdbcUrl != null && jdbcUrl.startsWith("jdbc:mysql://")) {
            int schemeEnd = "jdbc:mysql://".length();
            int slashIdx = jdbcUrl.indexOf('/', schemeEnd);
            if (slashIdx > schemeEnd) {
                String hostPort = jdbcUrl.substring(schemeEnd, slashIdx);
                return "jdbc:mysql://" + hostPort + "/?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&allowMultiQueries=true";
            }
        }
        String host = System.getenv().getOrDefault("DB_HOST", DEFAULT_HOST);
        String port = System.getenv().getOrDefault("DB_PORT", DEFAULT_PORT);
        return String.format("jdbc:mysql://%s:%s/?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&allowMultiQueries=true",
                host, port);
    }
}
