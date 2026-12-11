package com.asoritau.assessment.processing.client;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;

import java.io.IOException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** The statistics service is replaced by a mock HTTP server; no network is used. */
class StatsPublisherTest {

    private MockRestServiceServer server;
    private StatsPublisher publisher;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://stats");
        server = MockRestServiceServer.bindTo(builder).build();
        publisher = new StatsPublisher(builder.build());
    }

    @Test
    void postsTheWordCountToTheStatisticsService() {
        server.expect(requestTo("http://stats/api/v1/stats/records"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json("{\"wordCount\":5}"))
                .andRespond(withNoContent());

        publisher.publish(5);

        server.verify();
    }

    @Test
    void swallowsAnErrorResponseSoTheCallerIsNeverAffected() {
        server.expect(requestTo("http://stats/api/v1/stats/records")).andRespond(withServerError());

        assertThatCode(() -> publisher.publish(5)).doesNotThrowAnyException();
        server.verify();
    }

    @Test
    void swallowsAConnectionFailureSoTheCallerIsNeverAffected() {
        server.expect(requestTo("http://stats/api/v1/stats/records"))
                .andRespond(withException(new IOException("Connection refused")));

        assertThatCode(() -> publisher.publish(5)).doesNotThrowAnyException();
        server.verify();
    }
}
