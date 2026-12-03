
package com.threads.backend.config;

import java.net.http.HttpClient;
import java.time.Duration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class CashfreeClientConfig {

    @Bean
    public RestClient cashfreeRestClient(CashfreeProperties properties) {
        if (properties.getAppId() == null || properties.getAppId().isBlank()
                || properties.getSecretKey() == null || properties.getSecretKey().isBlank()
                || properties.getApiVersion() == null || properties.getApiVersion().isBlank()
                || properties.getBaseUrl() == null || properties.getBaseUrl().isBlank()) {
            throw new IllegalStateException(
                    "Cashfree API configuration is incomplete");
        }

        // Never let a slow payment gateway tie up request threads indefinitely.
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();

        JdkClientHttpRequestFactory requestFactory =
                new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofSeconds(15));

        return RestClient.builder()
                .requestFactory(requestFactory)
                .baseUrl(properties.getBaseUrl())
                .defaultHeader("x-client-id", properties.getAppId())
                .defaultHeader("x-client-secret", properties.getSecretKey())
                .defaultHeader("x-api-version", properties.getApiVersion())
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }
}
