package com.asoritau.assessment.processing.model;

import java.util.List;

/** Response contract of the analysis service, returned unchanged to the caller. */
public record AnalysisResult(
        int wordCount,
        int characterCount,
        int byteCount,
        List<WordFrequency> topWords,
        List<String> sentences) {
}
