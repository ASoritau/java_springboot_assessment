package com.asoritau.assessment.analysis.service;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;

import com.asoritau.assessment.analysis.model.AnalysisResult;
import com.asoritau.assessment.analysis.model.WordFrequency;

/**
 * Pure, stateless text analysis. No I/O, so it is safe to call concurrently and trivial to unit test.
 *
 * <p>Definitions:
 * <ul>
 *   <li><b>word</b>: a run of letters/digits, optionally joined by an apostrophe or hyphen
 *       (so "don't" and "well-known" are one word each). Case-insensitive for frequency.</li>
 *   <li><b>characters</b>: Unicode code points, including whitespace and punctuation.</li>
 *   <li><b>bytes</b>: the UTF-8 encoded length of the text.</li>
 *   <li><b>sentence</b>: a trimmed, non-empty segment between sentence terminators ('.', '!', '?', ';',
 *       "...", or any run of these), terminator excluded. A '.' between two digits is a decimal
 *       point, not a terminator.</li>
 * </ul>
 */
@Service
public class TextAnalyzer {

    static final int TOP_WORDS_LIMIT = 10;

    private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}]+(?:['’-][\\p{L}\\p{N}]+)*");

    /**
     * A run of sentence-ending punctuation: '.', '!', '?', ';' or the ellipsis character. Runs such as
     * "...", "?!" or "!!" end one sentence, not several. A '.' with a digit on both sides ("3.50")
     * is a decimal point, not a terminator: it only counts when the previous character is not a
     * digit or the next character is not a digit.
     */
    private static final Pattern SENTENCE_TERMINATORS =
            Pattern.compile("(?:(?<!\\d)\\.|\\.(?!\\d)|[!?;…])+");

    private static final Comparator<Map.Entry<String, Integer>> MOST_FREQUENT_FIRST =
            Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey());

    public AnalysisResult analyze(String text) {
        Map<String, Integer> frequencies = new HashMap<>();
        int wordCount = 0;

        Matcher matcher = WORD.matcher(text);
        while (matcher.find()) {
            wordCount++;
            frequencies.merge(matcher.group().toLowerCase(Locale.ROOT), 1, Integer::sum);
        }

        return new AnalysisResult(
                wordCount,
                text.codePointCount(0, text.length()),
                text.getBytes(StandardCharsets.UTF_8).length,
                topWords(frequencies),
                sentences(text));
    }

    private List<WordFrequency> topWords(Map<String, Integer> frequencies) {
        return frequencies.entrySet().stream()
                .sorted(MOST_FREQUENT_FIRST)
                .limit(TOP_WORDS_LIMIT)
                .map(entry -> new WordFrequency(entry.getKey(), entry.getValue()))
                .toList();
    }

    private List<String> sentences(String text) {
        return Arrays.stream(SENTENCE_TERMINATORS.split(text))
                .map(String::trim)
                .filter(sentence -> !sentence.isEmpty())
                .toList();
    }
}
