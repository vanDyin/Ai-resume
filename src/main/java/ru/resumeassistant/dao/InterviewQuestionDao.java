package ru.resumeassistant.dao;

import ru.resumeassistant.db.ConnectionPool;
import ru.resumeassistant.model.SavedQuestions;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

/** Сохраняет ровно пять вопросов для одного разбора. */
public class InterviewQuestionDao {
    private final ConnectionPool pool = ConnectionPool.getInstance();

    public SavedQuestions findLatestForResume(int resumeId) {
        String sql = "SELECT q.question_text, v.content AS vacancy_text FROM interview_questions q "
                + "JOIN analyses a ON a.id = q.analysis_id LEFT JOIN vacancies v ON v.id = a.vacancy_id "
                + "WHERE a.id = (SELECT a2.id FROM analyses a2 JOIN interview_questions q2 ON q2.analysis_id = a2.id "
                + "WHERE a2.resume_id = ? ORDER BY q2.created_at DESC, q2.id DESC LIMIT 1) "
                + "ORDER BY q.question_number";
        Connection connection = null;
        try {
            connection = pool.takeConnection();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, resumeId);
                try (ResultSet rows = statement.executeQuery()) {
                    List<String> questions = new ArrayList<>();
                    String vacancyText = null;
                    while (rows.next()) {
                        vacancyText = rows.getString("vacancy_text");
                        questions.add(rows.getString("question_text"));
                    }
                    return questions.isEmpty() ? null : new SavedQuestions(vacancyText, questions);
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось прочитать сохранённые вопросы.", e);
        } finally {
            if (connection != null) pool.releaseConnection(connection);
        }
    }

    public void replaceForAnalysis(int analysisId, List<String> questions) {
        Connection connection = null;
        try {
            connection = pool.takeConnection();
            connection.setAutoCommit(false);
            try (PreparedStatement delete = connection.prepareStatement(
                    "DELETE FROM interview_questions WHERE analysis_id = ?")) {
                delete.setInt(1, analysisId);
                delete.executeUpdate();
            }
            try (PreparedStatement insert = connection.prepareStatement(
                    "INSERT INTO interview_questions(analysis_id, question_number, question_text) VALUES (?, ?, ?)")) {
                for (int i = 0; i < questions.size(); i++) {
                    insert.setInt(1, analysisId);
                    insert.setInt(2, i + 1);
                    insert.setString(3, questions.get(i));
                    insert.addBatch();
                }
                insert.executeBatch();
            }
            connection.commit();
        } catch (SQLException e) {
            if (connection != null) try { connection.rollback(); } catch (SQLException ignored) { }
            throw new IllegalStateException("Не удалось сохранить вопросы для подготовки к интервью.", e);
        } finally {
            if (connection != null) {
                try { connection.setAutoCommit(true); } catch (SQLException ignored) { }
                pool.releaseConnection(connection);
            }
        }
    }
}
