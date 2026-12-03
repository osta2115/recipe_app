package io.github.osta2115.recipeapp.common;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class UuidV7Test {

    @Test
    void shouldHaveVersion7AndRfcVariant() {
        UUID uuid = UuidV7.generate();

        assertThat(uuid.version()).isEqualTo(7);
        assertThat(uuid.variant()).isEqualTo(2);
    }

    @Test
    void shouldStoreTimestampInTop48Bits() {
        long epochMillis = 1_764_633_600_000L; // 2025-12-02T00:00:00Z

        UUID uuid = UuidV7.generate(epochMillis);

        assertThat(uuid.getMostSignificantBits() >>> 16).isEqualTo(epochMillis);
    }

    @Test
    void shouldGiveGreaterUuidForLaterTimestamp() {
        UUID earlier = UuidV7.generate(1_000L);
        UUID later = UuidV7.generate(1_001L);

        assertThat(later.toString()).isGreaterThan(earlier.toString());
    }

    @Test
    void shouldGenerateUniqueValues() {
        int count = 10_000;
        Set<UUID> uuids = new HashSet<>();

        for (int i = 0; i < count; i++) {
            uuids.add(UuidV7.generate());
        }

        assertThat(uuids).hasSize(count);
    }

    @Test
    void shouldRejectTimestampOutside48Bits() {
        assertThatIllegalArgumentException().isThrownBy(() -> UuidV7.generate(-1L));
        assertThatIllegalArgumentException().isThrownBy(() -> UuidV7.generate(1L << 48));
    }
}
