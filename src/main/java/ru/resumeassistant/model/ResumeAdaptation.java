package ru.resumeassistant.model;

import java.util.List;

/** Черновик адаптации и элементы, которые надо сверить с кандидатом. */
public class ResumeAdaptation {
    private final String adaptedText;
    private final List<String> unverifiedTerms;
    private final String warning;

    public ResumeAdaptation(String adaptedText, List<String> unverifiedTerms) {
        this(adaptedText, unverifiedTerms, "");
    }

    public ResumeAdaptation(String adaptedText, List<String> unverifiedTerms, String warning) {
        this.adaptedText = adaptedText;
        this.unverifiedTerms = unverifiedTerms;
        this.warning = warning;
    }

    public String getAdaptedText() {
        return adaptedText;
    }

    public List<String> getUnverifiedTerms() {
        return unverifiedTerms;
    }

    public String getWarning() {
        return warning;
    }
}
