package com.portafolio.agenda.domain.schedule;

import com.portafolio.agenda.domain.DomainRuleViolationException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalTime;

@Entity
@Table(name = "business_hours")
public class BusinessHours {

    @Id
    @Column(name = "day_of_week")
    private int dayOfWeek;

    @Column(nullable = false)
    private boolean closed;

    @Column(name = "opens_at")
    private LocalTime opensAt;

    @Column(name = "closes_at")
    private LocalTime closesAt;

    protected BusinessHours() {
    }

    public BusinessHours(int dayOfWeek, boolean closed, LocalTime opensAt, LocalTime closesAt) {
        validateDay(dayOfWeek);
        this.dayOfWeek = dayOfWeek;
        configure(closed, opensAt, closesAt);
    }

    public void configure(boolean closed, LocalTime opensAt, LocalTime closesAt) {
        if (closed) {
            if (opensAt != null || closesAt != null) {
                throw new DomainRuleViolationException(
                        "CLOSED_DAY_WITH_HOURS",
                        "Un día cerrado no puede tener horas de atención"
                );
            }
            this.closed = true;
            this.opensAt = null;
            this.closesAt = null;
            return;
        }

        if (opensAt == null || closesAt == null || !opensAt.isBefore(closesAt)) {
            throw new DomainRuleViolationException(
                    "INVALID_BUSINESS_HOURS",
                    "La apertura debe ser anterior al cierre"
            );
        }
        this.closed = false;
        this.opensAt = opensAt;
        this.closesAt = closesAt;
    }

    private static void validateDay(int value) {
        if (value < 1 || value > 7) {
            throw new DomainRuleViolationException(
                    "INVALID_DAY_OF_WEEK",
                    "El día de la semana debe estar entre 1 y 7"
            );
        }
    }

    public int getDayOfWeek() {
        return dayOfWeek;
    }

    public boolean isClosed() {
        return closed;
    }

    public LocalTime getOpensAt() {
        return opensAt;
    }

    public LocalTime getClosesAt() {
        return closesAt;
    }
}
