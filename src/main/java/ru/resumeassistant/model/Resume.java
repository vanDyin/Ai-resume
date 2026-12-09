package ru.resumeassistant.model;

/** Резюме, сохранённое в базе данных. */
public class Resume {
    private final int id;
    private final String fileName;
    private final String fileType;
    private final String content;

    public Resume(int id, String fileName, String fileType, String content) {
        this.id = id;
        this.fileName = fileName;
        this.fileType = fileType;
        this.content = content;
    }

    public int getId() {
        return id;
    }

    public String getFileName() {
        return fileName;
    }

    public String getFileType() {
        return fileType;
    }

    public String getContent() {
        return content;
    }
}
