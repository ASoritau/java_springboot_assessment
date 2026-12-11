package com.asoritau.assessment.processing.config;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * HTTP clients for the two downstream services. Both have explicit connect/read timeouts so a slow
 * or dead dependency cannot hold request threads indefinitely.
 */
@Configuration
public class ClientConfig {

    @Bean
    @Qualifier("analysisRestClient")
    RestClient analysisRestClient(
            @Value("${services.analysis.base-url}") String baseUrl,
            @Value("${services.analysis.connect-timeout:2s}") Duration connectTimeout,
            @Value("${services.analysis.read-timeout:10s}") Duration readTimeout) {
        return build(baseUrl, connectTimeout, readTimeout);
    }

    @Bean
    @Qualifier("statsRestClient")
    RestClient statsRestClient(
            @Value("${services.stats.base-url}") String baseUrl,
            @Value("${services.stats.connect-timeout:1s}") Duration connectTimeout,
            @Value("${services.stats.read-timeout:2s}") Duration readTimeout) {
        return build(baseUrl, connectTimeout, readTimeout);
    }

    private static RestClient build(String baseUrl, Duration connectTimeout, Duration readTimeout) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout((int) connectTimeout.toMillis());
        factory.setReadTimeout((int) readTimeout.toMillis());
        return RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }
}
