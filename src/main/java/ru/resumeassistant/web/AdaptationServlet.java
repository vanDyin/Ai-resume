package ru.resumeassistant.web;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonElement;
import ru.resumeassistant.model.ResumeAdaptation;
import ru.resumeassistant.service.ResumeAdaptationService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Возвращает вариант адаптации, не сохраняя его до подтверждения пользователя. */
@WebServlet("/api/adapt")
public class AdaptationServlet extends HttpServlet {
    private final Gson gson = new Gson();
    private final ResumeAdaptationService service = new ResumeAdaptationService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setContentType("application/json; charset=UTF-8");
        try {
            JsonObject body = JsonParser.parseString(readBody(request)).getAsJsonObject();
            String vacancyText = body.has("vacancyText") && !body.get("vacancyText").isJsonNull()
                    ? body.get("vacancyText").getAsString() : "";
            if (!body.has("selectedRequirements") || !body.get("selectedRequirements").isJsonArray()) {
                throw new IllegalArgumentException("Сначала проверьте требования вакансии.");
            }
            List<String> selectedRequirements = new ArrayList<>();
            for (JsonElement item : body.getAsJsonArray("selectedRequirements")) {
                if (!item.isJsonPrimitive() || !item.getAsJsonPrimitive().isString()) {
                    throw new IllegalArgumentException("Неверный список выбранных требований.");
                }
                String value = item.getAsString().trim();
                if (!value.isEmpty()) selectedRequirements.add(value);
            }
            ResumeAdaptation result = service.adapt(vacancyText, selectedRequirements);
            response.getWriter().write(gson.toJson(result));
        } catch (IllegalArgumentException e) {
            writeError(response, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        } catch (IllegalStateException e) {
            writeError(response, HttpServletResponse.SC_CONFLICT, e.getMessage());
        } catch (IOException e) {
            writeError(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE, e.getMessage());
        } catch (RuntimeException e) {
            writeError(response, HttpServletResponse.SC_BAD_REQUEST, "Передайте текст вакансии в JSON.");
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
