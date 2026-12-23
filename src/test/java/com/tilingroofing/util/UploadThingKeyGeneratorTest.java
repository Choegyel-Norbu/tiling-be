package com.tilingroofing.util;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

class UploadThingKeyGeneratorTest {

    @Test
    void appIdPrefixMatchesOfficialSdkForThisApp() {
        assertThat(UploadThingKeyGenerator.encodedAppId("mj2duw9tdo")).isEqualTo("BgASbCYvfENu");
    }

    @Test
    void appIdPrefixMatchesOfficialSdkForAnotherApp() {
        assertThat(UploadThingKeyGenerator.encodedAppId("g5h92ke5c1")).isEqualTo("Yi1HvRgUSkH1");
    }

    @Test
    void keyIsAppIdPrefixFollowedByUrlSafeSeed() {
        String key = UploadThingKeyGenerator.generateKey("mj2duw9tdo", "seed-123");

        String expectedSeed = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("seed-123".getBytes(StandardCharsets.UTF_8));
        assertThat(key).isEqualTo("BgASbCYvfENu" + expectedSeed);
    }

    @Test
    void differentSeedsProduceDifferentKeysWithSamePrefix() {
        String first = UploadThingKeyGenerator.generateKey("mj2duw9tdo", "a");
        String second = UploadThingKeyGenerator.generateKey("mj2duw9tdo", "b");

        assertThat(first).isNotEqualTo(second);
        assertThat(first).startsWith("BgASbCYvfENu");
        assertThat(second).startsWith("BgASbCYvfENu");
    }
}
