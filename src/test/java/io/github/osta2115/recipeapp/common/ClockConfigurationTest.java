package io.github.osta2115.recipeapp.common;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class ClockConfigurationTest {

    private final Clock clock = new ClockConfiguration().clock();

    @Test
    void shouldUseUtc() {
        assertThat(clock.getZone()).isEqualTo(ZoneOffset.UTC);
    }

    @Test
    void shouldTruncateToMicroseconds() {
        for (int i = 0; i < 100; i++) {
            Instant now = Instant.now(clock);

            assertThat(now.getNano() % 1_000).isZero();
        }
    }
}
