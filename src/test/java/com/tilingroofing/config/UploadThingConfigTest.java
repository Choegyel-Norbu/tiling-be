package com.tilingroofing.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

class UploadThingConfigTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    private UploadThingConfig config(String secret) {
        UploadThingConfig config = new UploadThingConfig();
        ReflectionTestUtils.setField(config, "apiSecret", secret);
        ReflectionTestUtils.setField(config, "appId", "configuredApp");
        ReflectionTestUtils.setField(config, "region", "sea1");
        return config;
    }

    @Test
    void v7TokenSuppliesKeyAppIdAndFirstRegion() {
        String token = Base64.getEncoder().encodeToString(
                "{\"apiKey\":\"sk_live_abc\",\"appId\":\"tokenApp\",\"regions\":[\"fra1\",\"sea1\"]}"
                        .getBytes(StandardCharsets.UTF_8));

        UploadThingCredentials credentials = config(token).uploadThingCredentials(objectMapper);

        assertThat(credentials).isEqualTo(new UploadThingCredentials("sk_live_abc", "tokenApp", "fra1"));
    }

    @Test
    void v7TokenWithoutAppIdOrRegionsFallsBackToConfiguredValues() {
        String token = Base64.getEncoder().encodeToString(
                "{\"apiKey\":\"sk_live_abc\"}".getBytes(StandardCharsets.UTF_8));

        UploadThingCredentials credentials = config(token).uploadThingCredentials(objectMapper);

        assertThat(credentials).isEqualTo(new UploadThingCredentials("sk_live_abc", "configuredApp", "sea1"));
    }

    @Test
    void rawApiKeyUsesConfiguredAppIdAndRegion() {
        UploadThingCredentials credentials = config(" sk_live_raw ").uploadThingCredentials(objectMapper);

        assertThat(credentials).isEqualTo(new UploadThingCredentials("sk_live_raw", "configuredApp", "sea1"));
    }

    @Test
    void missingSecretStillStartsWithBlankKey() {
        UploadThingCredentials credentials = config(null).uploadThingCredentials(objectMapper);

        assertThat(credentials.apiKey()).isEmpty();
        assertThat(credentials.appId()).isEqualTo("configuredApp");
    }
}
