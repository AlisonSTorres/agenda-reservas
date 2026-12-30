package com.portafolio.agenda.persistence;

import com.portafolio.agenda.domain.booking.Booking;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface BookingRepository extends JpaRepository<Booking, UUID>, JpaSpecificationExecutor<Booking> {

    @Override
    @EntityGraph(attributePaths = "service")
    java.util.Optional<Booking> findById(UUID bookingId);

    @Query("""
            select b from Booking b
            where b.service.id = :serviceId
              and b.status = com.portafolio.agenda.domain.booking.BookingStatus.CONFIRMED
              and (:excludedBookingId is null or b.id <> :excludedBookingId)
              and b.startsAt < :endsAt
              and b.endsAt > :startsAt
            order by b.startsAt asc
            """)
    List<Booking> findConfirmedOverlaps(
            @Param("serviceId") UUID serviceId,
            @Param("startsAt") Instant startsAt,
            @Param("endsAt") Instant endsAt,
            @Param("excludedBookingId") UUID excludedBookingId
    );
}
