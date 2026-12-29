package com.portafolio.agenda.domain.booking;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class TimeIntervalTest {

    private static final Instant TEN = Instant.parse("2026-01-15T10:00:00Z");
    private static final Instant TEN_THIRTY = Instant.parse("2026-01-15T10:30:00Z");
    private static final Instant ELEVEN = Instant.parse("2026-01-15T11:00:00Z");

    @Test
    void overlappingIntervalsAreDetected() {
        TimeInterval first = new TimeInterval(TEN, ELEVEN);
        TimeInterval second = new TimeInterval(TEN_THIRTY, ELEVEN);

        assertThat(first.overlaps(second)).isTrue();
    }

    @Test
    void consecutiveIntervalsAreAllowed() {
        TimeInterval first = new TimeInterval(TEN, TEN_THIRTY);
        TimeInterval second = new TimeInterval(TEN_THIRTY, ELEVEN);

        assertThat(first.overlaps(second)).isFalse();
    }
}
