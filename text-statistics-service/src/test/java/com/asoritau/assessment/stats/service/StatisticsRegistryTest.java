package com.asoritau.assessment.stats.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.asoritau.assessment.stats.model.StatsSnapshot;

class StatisticsRegistryTest {

    private MutableClock clock;
    private StatisticsRegistry registry;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        registry = new StatisticsRegistry(clock);
    }

    @Test
    void startsEmptyWithZeroAverages() {
        StatsSnapshot snapshot = registry.snapshot();

        assertThat(snapshot.totalWords()).isZero();
        assertThat(snapshot.totalTexts()).isZero();
        assertThat(snapshot.windowTexts()).isZero();
        assertThat(snapshot.averageWordsPerText()).isZero();
        assertThat(snapshot.averageWordsPerTextInWindow()).isZero();
    }

    @Test
    void accumulatesTotalsAndAverage() {
        registry.record(10);
        registry.record(20);
        registry.record(0);

        StatsSnapshot snapshot = registry.snapshot();

        assertThat(snapshot.totalWords()).isEqualTo(30);
        assertThat(snapshot.totalTexts()).isEqualTo(3);
        assertThat(snapshot.averageWordsPerText()).isEqualTo(10.0);
    }

    @Test
    void averageIsFractionalWhenWordsDoNotDivideEvenly() {
        registry.record(1);
        registry.record(2);

        assertThat(registry.snapshot().averageWordsPerText()).isEqualTo(1.5);
    }

    @Test
    void textsInsideTheWindowCountTowardTheWindowAverage() {
        registry.record(10);
        clock.advance(Duration.ofSeconds(30));
        registry.record(30);

        StatsSnapshot snapshot = registry.snapshot();

        assertThat(snapshot.windowTexts()).isEqualTo(2);
        assertThat(snapshot.averageWordsPerTextInWindow()).isEqualTo(20.0);
    }

    @Test
    void aTextJustUnderSixtySecondsOldIsStillInTheWindow() {
        registry.record(10);
        clock.advance(Duration.ofSeconds(59));

        assertThat(registry.snapshot().windowTexts()).isEqualTo(1);
    }

    @Test
    void aTextExactlySixtySecondsOldHasLeftTheWindow() {
        registry.record(10);
        clock.advance(Duration.ofSeconds(60));

        StatsSnapshot snapshot = registry.snapshot();

        assertThat(snapshot.windowTexts()).isZero();
        assertThat(snapshot.averageWordsPerTextInWindow()).isZero();
    }

    @Test
    void expiredTextsStillCountInLifetimeTotals() {
        registry.record(100);
        clock.advance(Duration.ofMinutes(10));

        StatsSnapshot snapshot = registry.snapshot();

        assertThat(snapshot.totalWords()).isEqualTo(100);
        assertThat(snapshot.totalTexts()).isEqualTo(1);
        assertThat(snapshot.averageWordsPerText()).isEqualTo(100.0);
        assertThat(snapshot.windowTexts()).isZero();
    }

    @Test
    void windowAverageIgnoresOldTextsWhileLifetimeAverageKeepsThem() {
        registry.record(100);
        clock.advance(Duration.ofSeconds(61));
        registry.record(10);

        StatsSnapshot snapshot = registry.snapshot();

        assertThat(snapshot.averageWordsPerTextInWindow()).isEqualTo(10.0);
        assertThat(snapshot.windowTexts()).isEqualTo(1);
        assertThat(snapshot.averageWordsPerText()).isEqualTo(55.0);
    }

    @Test
    void windowSlidesSoOnlyTheOldestEntriesExpire() {
        registry.record(10);
        clock.advance(Duration.ofSeconds(40));
        registry.record(20);
        clock.advance(Duration.ofSeconds(30));

        StatsSnapshot snapshot = registry.snapshot();

        assertThat(snapshot.windowTexts()).isEqualTo(1);
        assertThat(snapshot.averageWordsPerTextInWindow()).isEqualTo(20.0);
        assertThat(snapshot.totalTexts()).isEqualTo(2);
    }

    @Test
    void aZeroWordTextStillCountsAsAText() {
        registry.record(0);
        registry.record(10);

        StatsSnapshot snapshot = registry.snapshot();

        assertThat(snapshot.totalTexts()).isEqualTo(2);
        assertThat(snapshot.averageWordsPerText()).isEqualTo(5.0);
        assertThat(snapshot.windowTexts()).isEqualTo(2);
    }

    @Test
    void repeatedSnapshotsDoNotChangeTheState() {
        registry.record(10);

        assertThat(registry.snapshot()).isEqualTo(registry.snapshot());
    }

    @Test
    void concurrentRecordsAreNeitherLostNorDoubleCounted() throws Exception {
        int threads = 8;
        int recordsPerThread = 1_000;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Void>> futures = new ArrayList<>();
        for (int t = 0; t < threads; t++) {
            Callable<Void> task = () -> {
                start.await();
                for (int i = 0; i < recordsPerThread; i++) {
                    registry.record(2);
                    registry.snapshot();
                }
                return null;
            };
            futures.add(pool.submit(task));
        }
        start.countDown();
        for (Future<Void> future : futures) {
            future.get();
        }
        pool.shutdown();

        StatsSnapshot snapshot = registry.snapshot();

        assertThat(snapshot.totalTexts()).isEqualTo(threads * recordsPerThread);
        assertThat(snapshot.totalWords()).isEqualTo(2L * threads * recordsPerThread);
        assertThat(snapshot.windowTexts()).isEqualTo(threads * recordsPerThread);
        assertThat(snapshot.windowWords()).isEqualTo(2L * threads * recordsPerThread);
    }

    /** A clock the test can move forward, so window behaviour is tested without sleeping. */
    private static final class MutableClock extends Clock {

        private Instant now;

        MutableClock(Instant start) {
            this.now = start;
        }

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
