package com.portafolio.agenda.domain.booking;

import com.portafolio.agenda.domain.DomainRuleViolationException;

import java.time.Instant;
import java.util.Objects;

public record TimeInterval(Instant start, Instant end) {

    public TimeInterval {
        Objects.requireNonNull(start, "start es obligatorio");
        Objects.requireNonNull(end, "end es obligatorio");
        if (!start.isBefore(end)) {
            throw new DomainRuleViolationException(
                    "INVALID_TIME_RANGE",
                    "El inicio debe ser anterior al término"
            );
        }
    }

    public boolean overlaps(TimeInterval other) {
        Objects.requireNonNull(other, "other es obligatorio");
        return start.isBefore(other.end) && other.start.isBefore(end);
    }
}
