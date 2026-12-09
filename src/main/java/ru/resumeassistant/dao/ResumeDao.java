package ru.resumeassistant.dao;

import ru.resumeassistant.db.ConnectionPool;
import ru.resumeassistant.model.Resume;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/** SQL-операции для сохранённого базового резюме. */
public class ResumeDao {
    private final ConnectionPool pool = ConnectionPool.getInstance();

    public int save(String fileName, String fileType, String content) {
        String sql = "INSERT INTO resumes(file_name, file_type, content) VALUES (?, ?, ?)";
        Connection connection = null;
        try {
            connection = pool.takeConnection();
            try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                statement.setString(1, fileName);
                statement.setString(2, fileType);
                statement.setString(3, content);
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (keys.next()) {
                        return keys.getInt(1);
                    }
                    throw new SQLException("MySQL не вернул ID резюме");
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось сохранить резюме", e);
        } finally {
            pool.releaseConnection(connection);
        }
    }

    /** Возвращает последнее загруженное резюме или null, если БД пока пуста. */
    public Resume findLatest() {
        String sql = "SELECT id, file_name, file_type, content FROM resumes ORDER BY id DESC LIMIT 1";
        Connection connection = null;
        try {
            connection = pool.takeConnection();
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return null;
                }
                return new Resume(result.getInt("id"), result.getString("file_name"),
                        result.getString("file_type"), result.getString("content"));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось прочитать резюме", e);
        } finally {
            pool.releaseConnection(connection);
        }
    }
}
