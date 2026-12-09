package ru.resumeassistant.dao;

import ru.resumeassistant.db.ConnectionPool;
import ru.resumeassistant.model.ResumeVersion;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Сохраняет подтверждённый текст отдельной версией, не изменяя базовое резюме. */
public class ResumeVersionDao {
    private final ConnectionPool pool = ConnectionPool.getInstance();

    public List<ResumeVersion> findByResumeId(int resumeId) {
        String sql = "SELECT version_number, content, approved_at FROM resume_versions "
                + "WHERE resume_id = ? ORDER BY version_number DESC";
        List<ResumeVersion> versions = new ArrayList<>();
        Connection connection = null;
        try {
            connection = pool.takeConnection();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, resumeId);
                try (ResultSet result = statement.executeQuery()) {
                    while (result.next()) {
                        versions.add(new ResumeVersion(result.getInt("version_number"),
                                result.getString("content"), result.getTimestamp("approved_at")));
                    }
                }
            }
            return versions;
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось прочитать сохранённые версии резюме.", e);
        } finally {
            if (connection != null) pool.releaseConnection(connection);
        }
    }

    public int saveApproved(int resumeId, int analysisId, String content) {
        Connection connection = null;
        try {
            connection = pool.takeConnection();
            connection.setAutoCommit(false);
            int versionNumber = nextVersionNumber(connection, resumeId);
            String sql = "INSERT INTO resume_versions(resume_id, analysis_id, version_number, content) VALUES (?, ?, ?, ?)";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, resumeId);
                statement.setInt(2, analysisId);
                statement.setInt(3, versionNumber);
                statement.setString(4, content);
                statement.executeUpdate();
            }
            connection.commit();
            return versionNumber;
        } catch (SQLException e) {
            rollback(connection);
            throw new IllegalStateException("Не удалось сохранить подтверждённую версию резюме.", e);
        } finally {
            if (connection != null) {
                try { connection.setAutoCommit(true); } catch (SQLException ignored) { }
                pool.releaseConnection(connection);
            }
        }
    }

    private int nextVersionNumber(Connection connection, int resumeId) throws SQLException {
        String sql = "SELECT COALESCE(MAX(version_number), 0) + 1 FROM resume_versions WHERE resume_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, resumeId);
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getInt(1);
            }
        }
    }

    private void rollback(Connection connection) {
        if (connection != null) {
            try { connection.rollback(); } catch (SQLException ignored) { }
        }
    }
}
