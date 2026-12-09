package ru.resumeassistant.model;

import java.util.List;

/** Результат сопоставления базового резюме с вакансией. */
public class VacancyAnalysis {
    private final int id;
    private final String summary;
    private final int matchPercent;
    private final List<VacancyRequirement> requirements;
    private final List<String> mentionedTerms;

    public VacancyAnalysis(int id, String summary, int matchPercent, List<VacancyRequirement> requirements,
                           List<String> mentionedTerms) {
        this.id = id;
        this.summary = summary;
        this.matchPercent = matchPercent;
        this.requirements = requirements;
        this.mentionedTerms = mentionedTerms;
    }

    public int getId() {
        return id;
    }

    public String getSummary() {
        return summary;
    }

    public int getMatchPercent() {
        return matchPercent;
    }

    public List<VacancyRequirement> getRequirements() {
        return requirements;
    }

    public List<String> getMentionedTerms() { return mentionedTerms; }
}
