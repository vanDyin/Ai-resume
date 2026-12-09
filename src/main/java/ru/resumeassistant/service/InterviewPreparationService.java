package ru.resumeassistant.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import ru.resumeassistant.dao.AnalysisDao;
import ru.resumeassistant.dao.InterviewQuestionDao;
import ru.resumeassistant.dao.ResumeDao;
import ru.resumeassistant.model.InterviewPreparation;
import ru.resumeassistant.model.Resume;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Формирует и сохраняет пять вопросов по фактам резюме и необязательной вакансии. */
public class InterviewPreparationService {
    private static final String SYSTEM_PROMPT =
            "Ты готовишь соискателя к интервью. Отвечай только JSON с массивом questions ровно из пяти строк. " +
            "Задавай потенциальные вопросы о подтверждённом опыте и темах вакансии. " +
            "Не утверждай, что у кандидата есть навыки, которых нет в резюме.";

    private final ResumeDao resumeDao = new ResumeDao();
    private final AnalysisDao analysisDao = new AnalysisDao();
    private final InterviewQuestionDao questionDao = new InterviewQuestionDao();
    private final OllamaClient ollamaClient = new OllamaClient();

    public InterviewPreparation generate(int analysisId, String vacancyText) throws IOException {
        Resume resume = resumeDao.findLatest();
        if (resume == null) throw new IllegalStateException("Сначала загрузите базовое резюме.");
        if (analysisId > 0 && !analysisDao.belongsToResume(analysisId, resume.getId())) {
            throw new IllegalStateException("Резюме изменилось или анализ не найден. Обновите страницу и выполните анализ заново.");
        }
        if (vacancyText == null) vacancyText = "";

        String prompt = "РЕЗЮМЕ:\n" + resume.getContent()
                + "\n\nВАКАНСИЯ (может быть пустой):\n" + vacancyText;
        List<String> questions = parseQuestions(ollamaClient.chatJson(SYSTEM_PROMPT, prompt));
        int savedAnalysisId = analysisId > 0 ? analysisId : analysisDao.saveResumeOnly(resume.getId());
        questionDao.replaceForAnalysis(savedAnalysisId, questions);
        return new InterviewPreparation(savedAnalysisId, questions);
    }

    private List<String> parseQuestions(String answer) throws IOException {
        try {
            JsonArray items = JsonParser.parseString(answer).getAsJsonObject().getAsJsonArray("questions");
            List<String> questions = new ArrayList<>();
            for (JsonElement item : items) {
                String question;
                if (item.isJsonObject()) {
                    JsonElement value = item.getAsJsonObject().get("question");
                    question = value == null ? "" : value.getAsString().trim();
                } else {
                    question = item.getAsString().trim();
                    // Иногда модель заворачивает вопрос в строку с JSON — извлекаем сам вопрос.
                    if (question.startsWith("{")) {
                        JsonElement value = JsonParser.parseString(question).getAsJsonObject().get("question");
                        if (value != null) question = value.getAsString().trim();
                    }
                }
                if (question.isEmpty()) throw new IOException("Модель вернула пустой вопрос.");
                questions.add(question);
            }
            if (questions.size() != 5) throw new IOException("Модель должна вернуть ровно пять вопросов.");
            return questions;
        } catch (RuntimeException e) {
            throw new IOException("Не удалось разобрать пять вопросов от модели Ollama.", e);
        }
    }
}
