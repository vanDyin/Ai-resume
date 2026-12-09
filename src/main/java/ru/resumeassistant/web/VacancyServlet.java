package ru.resumeassistant.web;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import ru.resumeassistant.model.VacancyAnalysis;
import ru.resumeassistant.service.VacancyAnalysisService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.IOException;

/** JSON endpoint для разбора вставленного текста вакансии. */
@WebServlet("/api/analyze")
public class VacancyServlet extends HttpServlet {
    private final Gson gson = new Gson();
    private final VacancyAnalysisService service = new VacancyAnalysisService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setContentType("application/json; charset=UTF-8");

        JsonObject body;
        try {
            body = JsonParser.parseString(readBody(request)).getAsJsonObject();
        } catch (RuntimeException e) {
            writeError(response, HttpServletResponse.SC_BAD_REQUEST, "Передайте текст вакансии в JSON.");
            return;
        }

        if (!body.has("vacancyText") || body.get("vacancyText").isJsonNull()) {
            writeError(response, HttpServletResponse.SC_BAD_REQUEST, "В JSON отсутствует vacancyText.");
            return;
        }

        try {
            VacancyAnalysis analysis = service.analyze(body.get("vacancyText").getAsString());
            response.getWriter().write(gson.toJson(analysis));
        } catch (IllegalArgumentException e) {
            writeError(response, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        } catch (IllegalStateException e) {
            writeError(response, HttpServletResponse.SC_CONFLICT, e.getMessage());
        } catch (IOException e) {
            writeError(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE, e.getMessage());
        }
    }

    private String readBody(HttpServletRequest request) throws IOException {
        StringBuilder body = new StringBuilder();
        char[] buffer = new char[2048];
        int count;
        try (BufferedReader reader = request.getReader()) {
            while ((count = reader.read(buffer)) != -1) {
                body.append(buffer, 0, count);
            }
        }
        return body.toString();
    }

    private void writeError(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        JsonObject error = new JsonObject();
        error.addProperty("error", message);
        response.getWriter().write(gson.toJson(error));
    }
}
