package com.asoritau.assessment.analysis.model;

import java.util.List;

public record AnalysisResult(
        int wordCount,
        int characterCount,
        int byteCount,
        List<WordFrequency> topWords,
        List<String> sentences) {
}
