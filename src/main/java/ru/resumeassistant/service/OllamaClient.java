package ru.resumeassistant.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.Gson;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.ResourceBundle;

/** Отправляет JSON-запрос локальной модели Ollama и возвращает её текстовый ответ. */
public class OllamaClient {
    private final String baseUrl;
    private final String model;
    private final int connectTimeout;
    private final int readTimeout;
    private final Gson gson = new Gson();

    public OllamaClient() {
        ResourceBundle settings = ResourceBundle.getBundle("ollama");
        String configuredUrl = System.getenv("OLLAMA_URL");
        baseUrl = (configuredUrl == null || configuredUrl.trim().isEmpty()
                ? settings.getString("ollama.url") : configuredUrl.trim()).replaceAll("/+$", "");
        model = settings.getString("ollama.model");
        connectTimeout = Integer.parseInt(settings.getString("ollama.connectTimeoutMillis"));
        readTimeout = Integer.parseInt(settings.getString("ollama.readTimeoutMillis"));
        ensureLocalAddress(baseUrl);
    }

    public String chatJson(String systemPrompt, String userPrompt) throws IOException {
        JsonObject request = new JsonObject();
        request.addProperty("model", model);
        request.addProperty("stream", false);
        request.addProperty("format", "json");
        JsonObject options = new JsonObject();
        options.addProperty("temperature", 0.1);
        // Не даём небольшой локальной модели зациклиться на длинном ответе.
        options.addProperty("num_predict", 1000);
        request.add("options", options);

        JsonArray messages = new JsonArray();
        messages.add(createMessage("system", systemPrompt));
        messages.add(createMessage("user", userPrompt));
        request.add("messages", messages);

        HttpURLConnection connection = null;
        int status;
        String response;
        try {
            URL endpoint = new URL(baseUrl + "/api/chat");
            connection = (HttpURLConnection) endpoint.openConnection();
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(connectTimeout);
            connection.setReadTimeout(readTimeout);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");

            byte[] body = gson.toJson(request).getBytes(StandardCharsets.UTF_8);
            connection.setFixedLengthStreamingMode(body.length);
            try (OutputStream output = connection.getOutputStream()) {
                output.write(body);
            }

            status = connection.getResponseCode();
            InputStream responseStream = status < 400 ? connection.getInputStream() : connection.getErrorStream();
            response = readText(responseStream);
        } catch (IOException e) {
            throw new IOException("Не удалось связаться с локальной Ollama. Запустите приложение Ollama и проверьте модель " + model + ".", e);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }

        if (status < 200 || status >= 300) {
            String detail = extractError(response);
            String message = "Локальная Ollama вернула HTTP " + status;
            if (!detail.isEmpty()) {
                message += ": " + detail;
            }
            message += ". Проверьте, что модель " + model + " установлена и доступна.";
            throw new IOException(message);
        }

        try {
            JsonElement parsed = JsonParser.parseString(response);
            return parsed.getAsJsonObject().getAsJsonObject("message").get("content").getAsString();
        } catch (RuntimeException e) {
            throw new IOException("Ollama вернула ответ в неожиданном формате.", e);
        }
    }

    private String extractError(String response) {
        try {
            JsonElement error = JsonParser.parseString(response).getAsJsonObject().get("error");
            if (error == null || error.isJsonNull()) {
                return "";
            }
            String message = error.getAsString().replaceAll("[\\r\\n]+", " ").trim();
            return message.length() > 300 ? message.substring(0, 300) + "…" : message;
        } catch (RuntimeException e) {
            return "";
        }
    }

    private JsonObject createMessage(String role, String content) {
        JsonObject message = new JsonObject();
        message.addProperty("role", role);
        message.addProperty("content", content);
        return message;
    }

    private String readText(InputStream input) throws IOException {
        if (input == null) {
            return "";
        }
        StringBuilder text = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                text.append(line);
            }
        }
        return text.toString();
    }

    private void ensureLocalAddress(String address) {
        try {
            URL url = new URL(address);
            String host = url.getHost().toLowerCase(Locale.ROOT);
            if (!"http".equals(url.getProtocol()) || url.getUserInfo() != null
                    || (!"localhost".equals(host) && !"127.0.0.1".equals(host) && !"[::1]".equals(host)
                    && !"::1".equals(host) && !"host.docker.internal".equals(host))) {
                throw new IllegalArgumentException("Ollama должна быть доступна только по локальному адресу.");
            }
        } catch (IOException e) {
            throw new IllegalArgumentException("Некорректный адрес Ollama в ollama.properties.", e);
        }
    }
}
