package ru.resumeassistant.service;

import ru.resumeassistant.dao.ResumeDao;
import ru.resumeassistant.dao.AnalysisDao;
import ru.resumeassistant.dao.ResumeVersionDao;
import ru.resumeassistant.model.Resume;

/** Проверяет ручное подтверждение и сохраняет отдельную версию резюме. */
public class ResumeApprovalService {
    private final ResumeDao resumeDao = new ResumeDao();
    private final AnalysisDao analysisDao = new AnalysisDao();
    private final ResumeVersionDao versionDao = new ResumeVersionDao();

    public int approve(int analysisId, String content, boolean factsConfirmed) {
        if (analysisId < 1) throw new IllegalArgumentException("Сначала выполните анализ вакансии.");
        if (content == null || content.trim().isEmpty()) throw new IllegalArgumentException("Текст версии не может быть пустым.");
        if (!factsConfirmed) throw new IllegalArgumentException("Перед сохранением подтвердите достоверность итогового текста.");
        Resume resume = resumeDao.findLatest();
        if (resume == null) throw new IllegalStateException("Сначала загрузите базовое резюме.");
        if (!analysisDao.belongsToResume(analysisId, resume.getId())) {
            throw new IllegalStateException("Резюме изменилось или анализ не найден. Обновите страницу и выполните анализ заново.");
        }
        return versionDao.saveApproved(resume.getId(), analysisId, content.trim());
    }
}
