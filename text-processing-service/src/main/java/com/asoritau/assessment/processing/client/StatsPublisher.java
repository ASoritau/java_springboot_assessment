package com.asoritau.assessment.processing.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.asoritau.assessment.processing.model.StatsRecordRequest;

/**
 * Reports each processed text's word count to the statistics service, fire-and-forget.
 * Statistics are secondary: if that service is down or slow, the caller's analysis result is
 * still returned and the failure is only logged (the data point is lost, which is the trade-off).
 */
@Component
public class StatsPublisher {

    private static final Logger log = LoggerFactory.getLogger(StatsPublisher.class);

    private final RestClient restClient;

    public StatsPublisher(@Qualifier("statsRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    @Async
    public void publish(int wordCount) {
        try {
            restClient.post()
                    .uri("/api/v1/stats/records")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new StatsRecordRequest(wordCount))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RuntimeException e) {
            log.warn("Could not record statistics for a text of {} words: {}", wordCount, e.getMessage());
        }
    }
}
