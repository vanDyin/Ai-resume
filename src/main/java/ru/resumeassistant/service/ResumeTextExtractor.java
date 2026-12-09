package ru.resumeassistant.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** Извлекает обычный текст из PDF, DOCX и TXT. */
public class ResumeTextExtractor {
    public String extract(String fileName, InputStream input) throws IOException {
        if (fileName == null || input == null) {
            throw new IOException("Не удалось прочитать файл резюме.");
        }

        String lowerName = fileName.toLowerCase(Locale.ROOT);
        if (!lowerName.endsWith(".pdf") && !lowerName.endsWith(".docx") && !lowerName.endsWith(".txt")) {
            throw new IOException("Поддерживаются только файлы PDF, DOCX и TXT.");
        }

        String text;
        try (InputStream source = input) {
            if (lowerName.endsWith(".pdf")) {
                text = extractPdf(readBytes(source));
            } else if (lowerName.endsWith(".docx")) {
                text = extractDocx(source);
            } else {
                text = new String(readBytes(source), StandardCharsets.UTF_8);
            }
        } catch (IOException | RuntimeException e) {
            throw new IOException("Не удалось прочитать файл. Проверьте, что он не повреждён и содержит текст.", e);
        }

        if (text == null || text.trim().isEmpty()) {
            throw new IOException("В файле не найден текст. Для сканированного PDF распознавание OCR пока не поддерживается.");
        }
        return text.trim();
    }

    private String extractPdf(byte[] bytes) throws IOException {
        try (PDDocument document = Loader.loadPDF(bytes)) {
            return new PDFTextStripper().getText(document);
        }
    }

    private String extractDocx(InputStream input) throws IOException {
        XWPFDocument document = new XWPFDocument(input);
        try (XWPFWordExtractor extractor = new XWPFWordExtractor(document)) {
            return extractor.getText();
        }
    }

    private byte[] readBytes(InputStream input) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int count;
        while ((count = input.read(buffer)) != -1) {
            output.write(buffer, 0, count);
        }
        return output.toByteArray();
    }
}
