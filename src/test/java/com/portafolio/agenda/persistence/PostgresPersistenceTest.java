package com.portafolio.agenda.persistence;

import com.portafolio.agenda.domain.booking.Booking;
import com.portafolio.agenda.domain.booking.BookingAudit;
import com.portafolio.agenda.domain.booking.BookingStatus;
import com.portafolio.agenda.domain.service.BusinessService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Testcontainers(disabledWithoutDocker = true)
class PostgresPersistenceTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine")
            .withDatabaseName("agenda_reservas_test")
            .withUsername("agenda")
            .withPassword("agenda");

    @DynamicPropertySource
    static void configureDatasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired
    private BusinessServiceRepository serviceRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private BookingAuditRepository auditRepository;

    @Test
    void persistsBookingAndFindsItsConfirmedOverlap() {
        BusinessService service = serviceRepository.saveAndFlush(
                new BusinessService("Corte clásico", 30)
        );
        Instant start = Instant.parse("2026-01-15T10:00:00Z");
        Instant end = Instant.parse("2026-01-15T10:30:00Z");

        Booking booking = bookingRepository.saveAndFlush(
                new Booking(service, "Ana Pérez", "+56911111111", start, end)
        );
        auditRepository.saveAndFlush(BookingAudit.created(booking, "admin-demo"));

        assertThat(bookingRepository.findConfirmedOverlaps(service.getId(), start, end, null))
                .hasSize(1)
                .first()
                .extracting(Booking::getStatus)
                .isEqualTo(BookingStatus.CONFIRMED);
        assertThat(auditRepository.findByBooking_IdOrderByOccurredAtAsc(booking.getId()))
                .hasSize(1);
    }
}
