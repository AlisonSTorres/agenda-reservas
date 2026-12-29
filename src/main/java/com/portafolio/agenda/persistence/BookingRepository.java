package com.portafolio.agenda.persistence;

import com.portafolio.agenda.domain.booking.Booking;
import com.portafolio.agenda.domain.booking.BookingStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface BookingRepository extends JpaRepository<Booking, UUID> {

    @Query("""
            select b from Booking b
            where (:from is null or b.startsAt >= :from)
              and (:to is null or b.startsAt < :to)
              and (:customer is null or lower(b.customerName) like lower(concat('%', :customer, '%')))
              and (:status is null or b.status = :status)
            order by b.startsAt asc
            """)
    @EntityGraph(attributePaths = "service")
    List<Booking> search(
            @Param("from") Instant from,
            @Param("to") Instant to,
            @Param("customer") String customer,
            @Param("status") BookingStatus status
    );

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
