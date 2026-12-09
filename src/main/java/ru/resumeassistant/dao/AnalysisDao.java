package ru.resumeassistant.dao;

import ru.resumeassistant.db.ConnectionPool;
import ru.resumeassistant.model.VacancyRequirement;
import ru.resumeassistant.model.SavedAnalysis;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.ArrayList;

/** Сохраняет вакансию, результат разбора и требования одной транзакцией. */
public class AnalysisDao {
    private final ConnectionPool pool = ConnectionPool.getInstance();

    public SavedAnalysis findLatestVacancyAnalysis(int resumeId) {
        String sql = "SELECT a.id, a.summary, a.match_percent, a.created_at, v.content "
                + "FROM analyses a JOIN vacancies v ON v.id = a.vacancy_id "
                + "WHERE a.resume_id = ? ORDER BY a.id DESC LIMIT 1";
        Connection connection = null;
        try {
            connection = pool.takeConnection();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, resumeId);
                try (ResultSet result = statement.executeQuery()) {
                    if (!result.next()) return null;
                    int analysisId = result.getInt("id");
                    String vacancyText = result.getString("content");
                    String summary = result.getString("summary");
                    int percent = result.getInt("match_percent");
                    java.sql.Timestamp createdAt = result.getTimestamp("created_at");
                    List<VacancyRequirement> requirements = new ArrayList<>();
                    try (PreparedStatement items = connection.prepareStatement(
                            "SELECT requirement_text, is_confirmed, resume_evidence FROM vacancy_requirements WHERE analysis_id = ? ORDER BY id")) {
                        items.setInt(1, analysisId);
                        try (ResultSet rows = items.executeQuery()) {
                            while (rows.next()) {
                                String evidence = rows.getString("resume_evidence");
                                requirements.add(new VacancyRequirement(rows.getString("requirement_text"),
                                        rows.getBoolean("is_confirmed"), evidence == null ? "" : evidence));
                            }
                        }
                    }
                    return new SavedAnalysis(vacancyText, summary, percent, createdAt, requirements);
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось прочитать сохранённый анализ.", e);
        } finally {
            if (connection != null) pool.releaseConnection(connection);
        }
    }

    /** Проверяет, что анализ относится к выбранному исходному резюме. */
    public boolean belongsToResume(int analysisId, int resumeId) {
        String sql = "SELECT id FROM analyses WHERE id = ? AND resume_id = ?";
        Connection connection = null;
        try {
            connection = pool.takeConnection();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, analysisId);
                statement.setInt(2, resumeId);
                try (ResultSet result = statement.executeQuery()) {
                    return result.next();
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось проверить связь анализа с резюме.", e);
        } finally {
            if (connection != null) pool.releaseConnection(connection);
        }
    }

    public int saveResumeOnly(int resumeId) {
        String sql = "INSERT INTO analyses(resume_id, vacancy_id, summary, match_percent) VALUES (?, NULL, ?, NULL)";
        Connection connection = null;
        try {
            connection = pool.takeConnection();
            try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                statement.setInt(1, resumeId);
                statement.setString(2, "Подготовка к интервью по базовому резюме.");
                statement.executeUpdate();
                return getGeneratedId(statement);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось создать запись подготовки к интервью.", e);
        } finally {
            if (connection != null) pool.releaseConnection(connection);
        }
    }

    public int save(int resumeId, String vacancyText, String summary, int matchPercent,
                    List<VacancyRequirement> requirements) {
        Connection connection = null;
        boolean originalAutoCommit = true;
        try {
            connection = pool.takeConnection();
            originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);

            int vacancyId = insertVacancy(connection, vacancyText);
            int analysisId = insertAnalysis(connection, resumeId, vacancyId, summary, matchPercent);
            insertRequirements(connection, analysisId, requirements);
            connection.commit();
            return analysisId;
        } catch (SQLException e) {
            rollback(connection);
            throw new IllegalStateException("Не удалось сохранить разбор вакансии", e);
        } finally {
            if (connection != null) {
                try {
                    connection.setAutoCommit(originalAutoCommit);
                } catch (SQLException ignored) {
                    // При ошибке соединение всё равно вернётся в пул.
                }
                pool.releaseConnection(connection);
            }
        }
    }

    private int insertVacancy(Connection connection, String vacancyText) throws SQLException {
        String sql = "INSERT INTO vacancies(content) VALUES (?)";
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, vacancyText);
            statement.executeUpdate();
            return getGeneratedId(statement);
        }
    }

    private int insertAnalysis(Connection connection, int resumeId, int vacancyId,
                               String summary, int matchPercent) throws SQLException {
        String sql = "INSERT INTO analyses(resume_id, vacancy_id, summary, match_percent) VALUES (?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, resumeId);
            statement.setInt(2, vacancyId);
            statement.setString(3, summary);
            statement.setInt(4, matchPercent);
            statement.executeUpdate();
            return getGeneratedId(statement);
        }
    }

    private void insertRequirements(Connection connection, int analysisId,
                                    List<VacancyRequirement> requirements) throws SQLException {
        String sql = "INSERT INTO vacancy_requirements(analysis_id, requirement_text, is_confirmed, resume_evidence) VALUES (?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (VacancyRequirement requirement : requirements) {
                statement.setInt(1, analysisId);
                statement.setString(2, requirement.getText());
                statement.setBoolean(3, requirement.isConfirmed());
                statement.setString(4, requirement.getEvidence().isEmpty() ? null : requirement.getEvidence());
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    private int getGeneratedId(PreparedStatement statement) throws SQLException {
        try (ResultSet keys = statement.getGeneratedKeys()) {
            if (!keys.next()) {
                throw new SQLException("MySQL не вернул ID новой записи");
            }
            return keys.getInt(1);
        }
    }

    private void rollback(Connection connection) {
        if (connection != null) {
            try {
                connection.rollback();
            } catch (SQLException ignored) {
                // Сохраняем исходную ошибку SQL для понятного сообщения.
            }
        }
    }
}
