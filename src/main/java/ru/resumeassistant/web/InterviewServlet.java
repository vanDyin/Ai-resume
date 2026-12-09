package ru.resumeassistant.web;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import ru.resumeassistant.model.InterviewPreparation;
import ru.resumeassistant.service.InterviewPreparationService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.IOException;

/** JSON endpoint для генерации пяти вопросов для интервью. */
@WebServlet("/api/interview")
public class InterviewServlet extends HttpServlet {
    private final Gson gson = new Gson();
    private final InterviewPreparationService service = new InterviewPreparationService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setContentType("application/json; charset=UTF-8");
        try {
            JsonObject body = JsonParser.parseString(readBody(request)).getAsJsonObject();
            int analysisId = body.has("analysisId") ? body.get("analysisId").getAsInt() : 0;
            String vacancyText = body.has("vacancyText") && !body.get("vacancyText").isJsonNull()
                    ? body.get("vacancyText").getAsString() : "";
            InterviewPreparation result = service.generate(analysisId, vacancyText);
            response.getWriter().write(gson.toJson(result));
        } catch (IllegalStateException e) {
            writeError(response, HttpServletResponse.SC_CONFLICT, e.getMessage());
        } catch (IOException e) {
            writeError(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE, e.getMessage());
        } catch (RuntimeException e) {
            writeError(response, HttpServletResponse.SC_BAD_REQUEST, "Передайте данные подготовки в JSON.");
        }
    }

    private String readBody(HttpServletRequest request) throws IOException {
        StringBuilder body = new StringBuilder();
        char[] buffer = new char[2048];
        int count;
        try (BufferedReader reader = request.getReader()) {
            while ((count = reader.read(buffer)) != -1) body.append(buffer, 0, count);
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
