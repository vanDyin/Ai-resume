package ru.resumeassistant.web;

import ru.resumeassistant.dao.ResumeDao;
import ru.resumeassistant.dao.ResumeVersionDao;
import ru.resumeassistant.dao.AnalysisDao;
import ru.resumeassistant.dao.InterviewQuestionDao;
import ru.resumeassistant.model.Resume;
import ru.resumeassistant.service.ResumeTextExtractor;

import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.Part;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Locale;

/** Загружает базовое резюме и показывает последнее сохранённое. */
@WebServlet("/resume")
@MultipartConfig(maxFileSize = 10 * 1024 * 1024, maxRequestSize = 12 * 1024 * 1024)
public class ResumeServlet extends HttpServlet {
    private final ResumeTextExtractor extractor = new ResumeTextExtractor();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        showPage(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");

        try {
            Part file = request.getPart("resume-file");
            if (file == null || file.getSize() == 0) {
                request.setAttribute("error", "Сначала выберите файл резюме.");
            } else {
                String fileName = file.getSubmittedFileName();
                String content = extractor.extract(fileName, file.getInputStream());
                new ResumeDao().save(fileName, getFileType(fileName), content);
                request.setAttribute("message", "Резюме прочитано и сохранено.");
            }
        } catch (IllegalStateException e) {
            request.setAttribute("error", containsSqlException(e)
                    ? databaseErrorMessage(e) : "Файл слишком большой или не удалось прочитать его.");
        } catch (IOException e) {
            request.setAttribute("error", e.getMessage());
        }

        showPage(request, response);
    }

    private void showPage(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            Resume resume = new ResumeDao().findLatest();
            request.setAttribute("resume", resume);
            if (resume != null) {
                request.setAttribute("versions", new ResumeVersionDao().findByResumeId(resume.getId()));
                request.setAttribute("savedAnalysis", new AnalysisDao().findLatestVacancyAnalysis(resume.getId()));
                request.setAttribute("savedQuestions", new InterviewQuestionDao().findLatestForResume(resume.getId()));
            }
        } catch (IllegalStateException e) {
            request.setAttribute("error", databaseErrorMessage(e));
        }
        request.getRequestDispatcher("/index.jsp").forward(request, response);
    }

    private String getFileType(String fileName) {
        return fileName.substring(fileName.lastIndexOf('.') + 1).toUpperCase(Locale.ROOT);
    }

    private boolean containsSqlException(Throwable error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException) return true;
        }
        return false;
    }

    private String databaseErrorMessage(Throwable error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException) {
                SQLException sqlError = (SQLException) cause;
                int code = sqlError.getErrorCode();
                if (code == 1045 || code == 1698) {
                    return "MySQL отклонил логин или пароль. Один раз настройте подключение командой "
                            + "python3 scripts/configure-local-db.py и обновите страницу.";
                }
                if (code == 2002 || code == 2003 || "08S01".equals(sqlError.getSQLState())) {
                    return "MySQL не отвечает. Запустите его командой brew services start mysql.";
                }
                if (code == 1049) {
                    return "База resume_assistant не найдена. Создайте её схемой src/main/resources/db/schema.sql.";
                }
                return "MySQL вернул ошибку подключения (код " + code + "). Проверьте настройки в "
                        + "~/.resume-assistant/database.properties.";
            }
        }
        return "Не удалось прочитать настройки MySQL. Запустите python3 scripts/configure-local-db.py.";
    }
}
