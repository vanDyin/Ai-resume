package ru.resumeassistant.model;

import java.sql.Timestamp;

/** Подтверждённая пользователем версия резюме. */
public class ResumeVersion {
    private final int versionNumber;
    private final String content;
    private final Timestamp approvedAt;

    public ResumeVersion(int versionNumber, String content, Timestamp approvedAt) {
        this.versionNumber = versionNumber;
        this.content = content;
        this.approvedAt = approvedAt;
    }

    public int getVersionNumber() { return versionNumber; }
    public String getContent() { return content; }
    public Timestamp getApprovedAt() { return approvedAt; }
}
