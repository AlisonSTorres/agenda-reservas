package com.portafolio.agenda.domain.booking;

import com.portafolio.agenda.domain.DomainRuleViolationException;
import com.portafolio.agenda.domain.service.BusinessService;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BookingTest {

    private static final Instant START = Instant.parse("2026-01-15T10:00:00Z");
    private static final Instant END = Instant.parse("2026-01-15T10:30:00Z");

    @Test
    void newBookingStartsConfirmed() {
        Booking booking = booking();

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
    }

    @Test
    void cancellationChangesStatusAndSecondCancellationIsNoOp() {
        Booking booking = booking();

        assertThat(booking.cancel()).isTrue();
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(booking.cancel()).isFalse();
    }

    @Test
    void cancelledBookingCannotBeCompleted() {
        Booking booking = booking();
        booking.cancel();

        assertThatThrownBy(booking::complete)
                .isInstanceOf(DomainRuleViolationException.class)
                .hasMessage("Solo una reserva confirmada puede modificarse");
    }

    private static Booking booking() {
        BusinessService service = new BusinessService("Corte clásico", 30);
        return new Booking(service, "Ana Pérez", "+56911111111", START, END);
    }
}
