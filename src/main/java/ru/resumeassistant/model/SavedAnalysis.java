package ru.resumeassistant.model;

import java.sql.Timestamp;
import java.util.List;

/** Сохранённый анализ вакансии для повторного просмотра. */
public class SavedAnalysis {
    private final String vacancyText;
    private final String summary;
    private final int matchPercent;
    private final Timestamp createdAt;
    private final List<VacancyRequirement> requirements;

    public SavedAnalysis(String vacancyText, String summary, int matchPercent, Timestamp createdAt,
                         List<VacancyRequirement> requirements) {
        this.vacancyText = vacancyText;
        this.summary = summary;
        this.matchPercent = matchPercent;
        this.createdAt = createdAt;
        this.requirements = requirements;
    }

    public String getVacancyText() { return vacancyText; }
    public String getSummary() { return summary; }
    public int getMatchPercent() { return matchPercent; }
    public Timestamp getCreatedAt() { return createdAt; }
    public List<VacancyRequirement> getRequirements() { return requirements; }
}
