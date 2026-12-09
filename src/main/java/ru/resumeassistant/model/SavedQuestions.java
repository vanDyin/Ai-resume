package ru.resumeassistant.model;

import java.util.List;

/** Последние сохранённые вопросы и текст вакансии, к которой они относятся. */
public class SavedQuestions {
    private final String vacancyText;
    private final List<String> questions;

    public SavedQuestions(String vacancyText, List<String> questions) {
        this.vacancyText = vacancyText;
        this.questions = questions;
    }

    public String getVacancyText() { return vacancyText; }
    public List<String> getQuestions() { return questions; }
}
