package com.asoritau.assessment.stats.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;

import org.springframework.stereotype.Component;

import com.asoritau.assessment.stats.model.StatsSnapshot;

/**
 * In-memory statistics. Lifetime totals are plain counters; the 60-second window is a queue of
 * (timestamp, wordCount) entries from which expired entries are evicted on every write and read,
 * with the window sum maintained incrementally so reads are O(expired entries), not O(window size).
 *
 * <p>All state changes happen under one lock, so a snapshot is always internally consistent.
 */
@Component
public class StatisticsRegistry {

    static final Duration WINDOW = Duration.ofSeconds(60);

    private record Entry(Instant at, int words) {
    }

    private final Clock clock;
    private final Deque<Entry> recent = new ArrayDeque<>();
    private long totalWords;
    private long totalTexts;
    private long windowWords;

    public StatisticsRegistry(Clock clock) {
        this.clock = clock;
    }

    public synchronized void record(int wordCount) {
        Instant now = clock.instant();
        evictExpired(now);
        recent.addLast(new Entry(now, wordCount));
        totalWords += wordCount;
        totalTexts++;
        windowWords += wordCount;
    }

    public synchronized StatsSnapshot snapshot() {
        evictExpired(clock.instant());
        return new StatsSnapshot(totalWords, totalTexts, windowWords, recent.size());
    }

    private void evictExpired(Instant now) {
        Instant cutoff = now.minus(WINDOW);
        while (!recent.isEmpty() && !recent.peekFirst().at().isAfter(cutoff)) {
            windowWords -= recent.removeFirst().words();
        }
    }
}
