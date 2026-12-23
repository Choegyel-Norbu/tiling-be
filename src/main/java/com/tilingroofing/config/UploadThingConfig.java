package com.tilingroofing.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Base64;

/**
 * Configuration class for UploadThing integration.
 * Loads configuration from application.properties.
 */
@Configuration
public class UploadThingConfig {

    @Value("${uploadthing.api.base-url:https://api.uploadthing.com/v5}")
    private String baseUrl;

    @Value("${uploadthing.api.secret:}")
    private String apiSecret;

    @Value("${uploadthing.api.app-id:}")
    private String appId;

    @Value("${uploadthing.api.region:sea1}")
    private String region;

    @Value("${uploadthing.api.timeout:30s}")
    private Duration timeout;

    @Value("${uploadthing.api.retry.max-attempts:3}")
    private int maxRetryAttempts;

    @Value("${uploadthing.api.retry.backoff-delay:1s}")
    private Duration backoffDelay;

    @Bean
    public HttpClient uploadThingHttpClient() {
        return HttpClient.newBuilder()
                .connectTimeout(timeout)
                .build();
    }

    @Bean
    public UploadThingCredentials uploadThingCredentials(ObjectMapper objectMapper) {
        String secret = apiSecret == null ? "" : apiSecret.trim();
        try {
            JsonNode token = objectMapper.readTree(Base64.getDecoder().decode(secret));
            if (token != null && token.hasNonNull("apiKey")) {
                String tokenAppId = token.hasNonNull("appId") ? token.get("appId").asText() : appId;
                JsonNode regions = token.get("regions");
                String tokenRegion = regions != null && regions.isArray() && !regions.isEmpty()
                        ? regions.get(0).asText() : region;
                return new UploadThingCredentials(token.get("apiKey").asText(), tokenAppId, tokenRegion);
            }
        } catch (Exception ignored) {
        }
        return new UploadThingCredentials(secret, appId, region);
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public String getApiSecret() {
        return apiSecret;
    }

    public String getAppId() {
        return appId;
    }

    public Duration getTimeout() {
        return timeout;
    }

    public int getMaxRetryAttempts() {
        return maxRetryAttempts;
    }

    public Duration getBackoffDelay() {
        return backoffDelay;
    }
}

