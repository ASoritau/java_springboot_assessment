package com.asoritau.assessment.stats.model;

public record StatsResponse(
        long totalWordsProcessed,
        long totalTextsProcessed,
        double averageWordsPerText,
        double averageWordsPerTextLast60Seconds,
        long textsProcessedLast60Seconds) {

    public static StatsResponse from(StatsSnapshot snapshot) {
        return new StatsResponse(
                snapshot.totalWords(),
                snapshot.totalTexts(),
                snapshot.averageWordsPerText(),
                snapshot.averageWordsPerTextInWindow(),
                snapshot.windowTexts());
    }
}
