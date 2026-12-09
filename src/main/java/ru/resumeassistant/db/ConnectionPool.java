package ru.resumeassistant.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;
import java.util.ResourceBundle;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

/** Небольшой пул JDBC-соединений по образцу лабораторной работы. */
public class ConnectionPool {
    private static ConnectionPool instance;

    private final BlockingQueue<Connection> connections;
    private final String url;
    private final String user;
    private final String password;

    private ConnectionPool() {
        ResourceBundle settings = ResourceBundle.getBundle("database");
        Properties localSettings = loadLocalSettings();
        url = setting(settings, localSettings, "DB_URL", "db.url");
        user = setting(settings, localSettings, "DB_USER", "db.user");
        password = setting(settings, localSettings, "DB_PASSWORD", "db.password");
        int poolSize = Integer.parseInt(settings.getString("db.poolSize"));
        connections = new ArrayBlockingQueue<>(poolSize);

        try {
            Class.forName(settings.getString("db.driver"));
            for (int i = 0; i < poolSize; i++) {
                connections.add(DriverManager.getConnection(url, user, password));
            }
        } catch (Exception e) {
            closeAll();
            throw new IllegalStateException("Не удалось подключиться к MySQL", e);
        }
    }

    private Properties loadLocalSettings() {
        Properties localSettings = new Properties();
        Path path = Paths.get(System.getProperty("user.home"), ".resume-assistant", "database.properties");
        if (!Files.exists(path)) {
            return localSettings;
        }
        try (InputStream input = Files.newInputStream(path);
             InputStreamReader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
            localSettings.load(reader);
            return localSettings;
        } catch (IOException e) {
            throw new IllegalStateException("Не удалось прочитать локальные настройки MySQL: " + path, e);
        }
    }

    private String setting(ResourceBundle settings, Properties localSettings,
                           String environmentName, String propertyName) {
        String environmentValue = System.getenv(environmentName);
        if (environmentValue != null && !environmentValue.isEmpty()) {
            return environmentValue;
        }
        String localValue = localSettings.getProperty(propertyName);
        return localValue == null ? settings.getString(propertyName) : localValue;
    }

    public static synchronized ConnectionPool getInstance() {
        if (instance == null) {
            instance = new ConnectionPool();
        }
        return instance;
    }

    public Connection takeConnection() throws SQLException {
        try {
            Connection connection = connections.take();
            if (connection.isClosed() || !connection.isValid(2)) {
                connection.close();
                return DriverManager.getConnection(url, user, password);
            }
            return connection;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new SQLException("Ожидание соединения с БД прервано", e);
        }
    }

    public void releaseConnection(Connection connection) {
        if (connection == null) {
            return;
        }
        if (!connections.offer(connection)) {
            closeQuietly(connection);
        }
    }

    public static synchronized void shutdown() {
        if (instance != null) {
            instance.closeAll();
            instance = null;
        }
    }

    private void closeAll() {
        for (Connection connection : connections) {
            closeQuietly(connection);
        }
        connections.clear();
    }

    private void closeQuietly(Connection connection) {
        try {
            connection.close();
        } catch (SQLException ignored) {
            // При завершении приложения закрываем остальные соединения.
        }
    }
}
