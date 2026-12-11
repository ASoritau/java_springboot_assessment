package com.asoritau.assessment.stats.model;

/** Raw counters at one point in time; averages are derived and defined as 0 when there is no data. */
public record StatsSnapshot(long totalWords, long totalTexts, long windowWords, long windowTexts) {

    public double averageWordsPerText() {
        return average(totalWords, totalTexts);
    }

    public double averageWordsPerTextInWindow() {
        return average(windowWords, windowTexts);
    }

    private static double average(long words, long texts) {
        return texts == 0 ? 0.0 : (double) words / texts;
    }
}
