package ru.resumeassistant.web;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import ru.resumeassistant.service.ResumeApprovalService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.IOException;

/** Сохраняет отдельную версию только после нажатия кнопки подтверждения. */
@WebServlet("/api/approve")
public class ApprovalServlet extends HttpServlet {
    private final Gson gson = new Gson();
    private final ResumeApprovalService service = new ResumeApprovalService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setContentType("application/json; charset=UTF-8");
        try {
            JsonObject body = JsonParser.parseString(readBody(request)).getAsJsonObject();
            int analysisId = body.get("analysisId").getAsInt();
            String content = body.get("content").getAsString();
            boolean factsConfirmed = body.has("factsConfirmed") && body.get("factsConfirmed").getAsBoolean();
            int versionNumber = service.approve(analysisId, content, factsConfirmed);
            JsonObject result = new JsonObject();
            result.addProperty("versionNumber", versionNumber);
            response.getWriter().write(gson.toJson(result));
        } catch (IllegalArgumentException e) {
            writeError(response, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        } catch (IllegalStateException e) {
            writeError(response, HttpServletResponse.SC_CONFLICT, e.getMessage());
        } catch (RuntimeException e) {
            writeError(response, HttpServletResponse.SC_BAD_REQUEST, "Передайте analysisId и content в JSON.");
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
