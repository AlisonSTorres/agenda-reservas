package com.portafolio.agenda.persistence;

import com.portafolio.agenda.domain.booking.BookingAudit;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface BookingAuditRepository extends JpaRepository<BookingAudit, UUID> {

    @EntityGraph(attributePaths = "booking")
    List<BookingAudit> findByBooking_IdOrderByOccurredAtAsc(UUID bookingId);
}
