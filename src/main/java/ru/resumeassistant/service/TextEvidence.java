package ru.resumeassistant.service;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Буквальный поиск полной фразы без словаря профессий. */
final class TextEvidence {
    private TextEvidence() { }

    static String find(String text, String phrase, boolean checkNegation) {
        String compactText = compact(text);
        String compactPhrase = compact(phrase);
        if (compactPhrase.isEmpty()) return "";
        // Символы + и # значимы: C, C++ и C# не считаются одним навыком.
        Pattern pattern = Pattern.compile("(?iu)(?<![\\p{L}\\p{N}+#])" + Pattern.quote(compactPhrase)
                + "(?![\\p{L}\\p{N}+#])");
        Matcher matcher = pattern.matcher(compactText);
        while (matcher.find()) {
            String preceding = compactText.substring(Math.max(0, matcher.start() - 90), matcher.start());
            if (!checkNegation || !hasNegation(preceding)) return matcher.group();
        }
        return "";
    }

    private static boolean hasNegation(String preceding) {
        String clause = preceding.replaceFirst("(?s)^.*[.!?;]", "");
        return Pattern.compile("(?iu)(не (работал[аи]? с|использовал[аи]?|применял[аи]?|знаю|умею|владею|"
                + "занимал[а-я]*|знаком[а]? с)|нет опыта(?: с)?|без опыта(?: с)?).{0,40}$")
                .matcher(clause).find();
    }

    private static String compact(String text) {
        return text == null ? "" : text.replace('ё', 'е').replace('Ё', 'Е').replaceAll("\\s+", " ").trim();
    }
}
