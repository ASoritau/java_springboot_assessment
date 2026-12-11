package com.asoritau.assessment.processing.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.io.IOException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import com.asoritau.assessment.processing.model.AnalysisResult;
import com.asoritau.assessment.processing.model.WordFrequency;

/** The analysis service is replaced by a mock HTTP server; no network is used. */
class AnalysisClientTest {

    private MockRestServiceServer server;
    private AnalysisClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://analysis");
        server = MockRestServiceServer.bindTo(builder).build();
        client = new AnalysisClient(builder.build());
    }

    @Test
    void postsTheTextAsJsonAndMapsTheResponse() {
        server.expect(requestTo("http://analysis/api/v1/analyses"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json("{\"text\":\"hello world. hello\"}"))
                .andRespond(withSuccess("""
                        {"wordCount":3,"characterCount":18,"byteCount":18,
                         "topWords":[{"word":"hello","count":2},{"word":"world","count":1}],
                         "sentences":["hello world","hello"]}
                        """, MediaType.APPLICATION_JSON));

        AnalysisResult result = client.analyze("hello world. hello");

        assertThat(result.wordCount()).isEqualTo(3);
        assertThat(result.characterCount()).isEqualTo(18);
        assertThat(result.byteCount()).isEqualTo(18);
        assertThat(result.topWords()).containsExactly(new WordFrequency("hello", 2), new WordFrequency("world", 1));
        assertThat(result.sentences()).containsExactly("hello world", "hello");
        server.verify();
    }

    @Test
    void mapsAnErrorResponseToBadGateway() {
        server.expect(requestTo("http://analysis/api/v1/analyses")).andRespond(withServerError());

        assertThatThrownBy(() -> client.analyze("text"))
                .isInstanceOfSatisfying(ResponseStatusException.class, e -> {
                    assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_GATEWAY);
                    assertThat(e.getReason()).contains("500");
                });
    }

    @Test
    void mapsAClientErrorResponseToBadGatewayBecauseTheCallerDidNotCauseIt() {
        server.expect(requestTo("http://analysis/api/v1/analyses")).andRespond(withStatus(HttpStatus.BAD_REQUEST));

        assertThatThrownBy(() -> client.analyze("text"))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_GATEWAY));
    }

    @Test
    void mapsAConnectionFailureToServiceUnavailable() {
        server.expect(requestTo("http://analysis/api/v1/analyses"))
                .andRespond(withException(new IOException("Connection refused")));

        assertThatThrownBy(() -> client.analyze("text"))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
    }
}
