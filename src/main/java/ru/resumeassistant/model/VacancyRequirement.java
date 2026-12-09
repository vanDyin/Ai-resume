package ru.resumeassistant.model;

/** Одно требование вакансии и найденное подтверждение в резюме. */
public class VacancyRequirement {
    private final String text;
    private final boolean confirmed;
    private final String evidence;
    public VacancyRequirement(String text, boolean confirmed, String evidence) {
        this.text = text;
        this.confirmed = confirmed;
        this.evidence = evidence;
    }

    public String getText() {
        return text;
    }

    public boolean isConfirmed() {
        return confirmed;
    }

    public String getEvidence() {
        return evidence;
    }
}
