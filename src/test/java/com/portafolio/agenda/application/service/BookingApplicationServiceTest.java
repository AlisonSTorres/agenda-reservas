package com.portafolio.agenda.application.service;

import com.portafolio.agenda.application.command.CancelBookingCommand;
import com.portafolio.agenda.application.command.CreateBookingCommand;
import com.portafolio.agenda.domain.DomainRuleViolationException;
import com.portafolio.agenda.domain.booking.Booking;
import com.portafolio.agenda.domain.booking.BookingAudit;
import com.portafolio.agenda.domain.booking.BookingStatus;
import com.portafolio.agenda.domain.schedule.BusinessHours;
import com.portafolio.agenda.domain.service.BusinessService;
import com.portafolio.agenda.persistence.BookingAuditRepository;
import com.portafolio.agenda.persistence.BookingRepository;
import com.portafolio.agenda.persistence.BusinessHoursRepository;
import com.portafolio.agenda.persistence.BusinessServiceRepository;
import com.portafolio.agenda.persistence.IdempotencyKeyRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingApplicationServiceTest {

    private static final UUID SERVICE_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final Instant NOW = Instant.parse("2026-01-15T08:00:00Z");
    private static final Instant START = Instant.parse("2026-01-15T13:00:00Z");
    private static final Instant END = Instant.parse("2026-01-15T13:30:00Z");

    @Mock
    private BusinessServiceRepository serviceRepository;

    @Mock
    private BusinessHoursRepository businessHoursRepository;

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private BookingAuditRepository auditRepository;

    @Mock
    private IdempotencyKeyRepository idempotencyKeyRepository;

    @Mock
    private EntityManager entityManager;

    @Mock
    private Query nativeQuery;

    private BookingApplicationService applicationService;
    private BusinessService service;
    private BusinessHours thursdayHours;

    @BeforeEach
    void setUp() {
        applicationService = new BookingApplicationService(
                serviceRepository,
                businessHoursRepository,
                bookingRepository,
                auditRepository,
                idempotencyKeyRepository,
                entityManager,
                Clock.fixed(NOW, ZoneOffset.UTC),
                "America/Santiago"
        );

        service = org.mockito.Mockito.mock(BusinessService.class);

        thursdayHours = new BusinessHours(4, false, LocalTime.of(9, 0), LocalTime.of(18, 0));
    }

    @Test
    void createsBookingAndAuditForValidRequest() {
        givenActiveService();
        givenServiceId();
        givenThursdayBusinessHours();
        givenAdvisoryLock();
        givenNoOverlap();
        when(bookingRepository.saveAndFlush(any(Booking.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Booking result = applicationService.create(new CreateBookingCommand(
                SERVICE_ID,
                "Ana Pérez",
                "+56911111111",
                START
        ));

        assertThat(result.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(result.getStartsAt()).isEqualTo(START);
        assertThat(result.getEndsAt()).isEqualTo(END);
        verify(auditRepository).saveAndFlush(any(BookingAudit.class));
    }

    @Test
    void rejectsBookingOutsideBusinessHoursBeforePersistence() {
        givenActiveService();
        givenThursdayBusinessHours();
        Instant beforeOpening = Instant.parse("2026-01-15T11:00:00Z");

        assertThatThrownBy(() -> applicationService.create(new CreateBookingCommand(
                SERVICE_ID,
                "Ana Pérez",
                null,
                beforeOpening
        )))
                .isInstanceOf(DomainRuleViolationException.class)
                .extracting(exception -> ((DomainRuleViolationException) exception).getCode())
                .isEqualTo("OUTSIDE_BUSINESS_HOURS");

        verify(bookingRepository, never()).saveAndFlush(any(Booking.class));
    }

    @Test
    void rejectsBookingWhenRepositoryFindsOverlap() {
        givenActiveService();
        givenServiceId();
        givenThursdayBusinessHours();
        givenAdvisoryLock();
        when(bookingRepository.findConfirmedOverlaps(
                eq(SERVICE_ID),
                any(Instant.class),
                any(Instant.class),
                isNull()
        )).thenReturn(List.of(org.mockito.Mockito.mock(Booking.class)));

        assertThatThrownBy(() -> applicationService.create(new CreateBookingCommand(
                SERVICE_ID,
                "Ana Pérez",
                null,
                START
        )))
                .isInstanceOf(DomainRuleViolationException.class)
                .extracting(exception -> ((DomainRuleViolationException) exception).getCode())
                .isEqualTo("BOOKING_OVERLAP");

        verify(bookingRepository, never()).saveAndFlush(any(Booking.class));
    }

    @Test
    void cancellationChangesStateAndCreatesAudit() {
        Booking booking = new Booking(service, "Ana Pérez", null, START, END);
        UUID bookingId = UUID.fromString("22222222-2222-2222-2222-222222222222");
        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(bookingRepository.saveAndFlush(booking)).thenReturn(booking);

        Booking result = applicationService.cancel(bookingId, new CancelBookingCommand("Cliente avisó"));

        assertThat(result.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        verify(auditRepository).saveAndFlush(any(BookingAudit.class));
    }

    private void givenActiveService() {
        when(service.isActive()).thenReturn(true);
        when(service.getDurationMinutes()).thenReturn(30);
        when(serviceRepository.findById(SERVICE_ID)).thenReturn(Optional.of(service));
    }

    private void givenServiceId() {
        when(service.getId()).thenReturn(SERVICE_ID);
    }

    private void givenThursdayBusinessHours() {
        when(businessHoursRepository.findById(4)).thenReturn(Optional.of(thursdayHours));
    }

    private void givenNoOverlap() {
        when(bookingRepository.findConfirmedOverlaps(
                eq(SERVICE_ID),
                any(Instant.class),
                any(Instant.class),
                isNull()
        )).thenReturn(List.of());
    }

    private void givenAdvisoryLock() {
        when(entityManager.createNativeQuery(any(String.class))).thenReturn(nativeQuery);
        when(nativeQuery.setParameter(any(String.class), any())).thenReturn(nativeQuery);
        when(nativeQuery.getSingleResult()).thenReturn(null);
    }
}
