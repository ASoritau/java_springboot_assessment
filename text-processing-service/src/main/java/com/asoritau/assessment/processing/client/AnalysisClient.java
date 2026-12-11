package com.asoritau.assessment.processing.client;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import com.asoritau.assessment.processing.model.AnalysisRequest;
import com.asoritau.assessment.processing.model.AnalysisResult;

/** Synchronous call to the analysis service; its failures are translated into gateway-style errors. */
@Component
public class AnalysisClient {

    private final RestClient restClient;

    public AnalysisClient(@Qualifier("analysisRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public AnalysisResult analyze(String text) {
        try {
            return restClient.post()
                    .uri("/api/v1/analyses")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new AnalysisRequest(text))
                    .retrieve()
                    .body(AnalysisResult.class);
        } catch (ResourceAccessException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Text analysis service is unavailable", e);
        } catch (RestClientResponseException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Text analysis service returned an error (" + e.getStatusCode().value() + ")", e);
        }
    }
}
