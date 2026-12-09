package ru.resumeassistant.model;

import java.util.List;

/** Сохранённые вопросы для подготовки к собеседованию. */
public class InterviewPreparation {
    private final int analysisId;
    private final List<String> questions;

    public InterviewPreparation(int analysisId, List<String> questions) {
        this.analysisId = analysisId;
        this.questions = questions;
    }

    public int getAnalysisId() { return analysisId; }
    public List<String> getQuestions() { return questions; }
}
