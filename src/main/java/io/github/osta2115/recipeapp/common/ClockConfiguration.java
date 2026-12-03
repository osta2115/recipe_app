package io.github.osta2115.recipeapp.common;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.Duration;

/**
 * Jedno źródło czasu dla całej aplikacji – kod bierze czas przez {@code Instant.now(clock)}, a testy mogą podać
 * {@code Clock.fixed(...)}.
 * <p>
 * UTC – niezależnie od strefy maszyny (laptop vs kontener). Tick co 1 µs – PostgreSQL przechowuje mikrosekundy,
 * więc wartość po zapisie i odczycie z bazy jest taka sama jak przed zapisem.
 */
@Configuration
class ClockConfiguration {

    @Bean
    Clock clock() {
        return Clock.tick(Clock.systemUTC(), Duration.ofNanos(1_000));
    }
}
