package com.portafolio.agenda.application.service;

import com.portafolio.agenda.application.command.CreateBookingCommand;
import com.portafolio.agenda.domain.DomainRuleViolationException;
import com.portafolio.agenda.domain.booking.Booking;
import com.portafolio.agenda.domain.schedule.BusinessHours;
import com.portafolio.agenda.domain.service.BusinessService;
import com.portafolio.agenda.persistence.BookingAuditRepository;
import com.portafolio.agenda.persistence.BookingRepository;
import com.portafolio.agenda.persistence.BusinessHoursRepository;
import com.portafolio.agenda.persistence.BusinessServiceRepository;
import com.portafolio.agenda.persistence.IdempotencyKeyRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.time.LocalTime;
import java.util.UUID;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class BookingConcurrencyTest {

    private static final Instant FUTURE_START = Instant.parse("2027-01-14T13:00:00Z");

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine")
            .withDatabaseName("agenda_reservas_concurrency_test")
            .withUsername("agenda")
            .withPassword("agenda");

    @DynamicPropertySource
    static void configureDatasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired
    private BookingApplicationService bookingApplicationService;

    @Autowired
    private BusinessServiceRepository serviceRepository;

    @Autowired
    private BusinessHoursRepository businessHoursRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private BookingAuditRepository auditRepository;

    @Autowired
    private IdempotencyKeyRepository idempotencyKeyRepository;

    @BeforeEach
    void cleanDatabase() {
        auditRepository.deleteAllInBatch();
        bookingRepository.deleteAllInBatch();
        idempotencyKeyRepository.deleteAllInBatch();
        businessHoursRepository.deleteAllInBatch();
        serviceRepository.deleteAllInBatch();
    }

    @AfterEach
    void verifyNoUnexpectedState() {
        assertThat(bookingRepository.count()).isLessThanOrEqualTo(1);
    }

    @Test
    void sameIdempotencyKeyReturnsOnePersistedBookingUnderConcurrency() throws Exception {
        BusinessService service = givenServiceAndHours();
        CreateBookingCommand command = commandFor(service, "Ana");
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<Booking> first = executor.submit(() -> createAfter(start, command, "same-key"));
            Future<Booking> second = executor.submit(() -> createAfter(start, command, "same-key"));
            start.countDown();

            Booking firstResult = first.get(20, TimeUnit.SECONDS);
            Booking secondResult = second.get(20, TimeUnit.SECONDS);

            assertThat(secondResult.getId()).isEqualTo(firstResult.getId());
            assertThat(bookingRepository.count()).isEqualTo(1);
            assertThat(idempotencyKeyRepository.count()).isEqualTo(1);
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void differentKeysForSameSlotAllowOnlyOneConcurrentBooking() throws Exception {
        BusinessService service = givenServiceAndHours();
        CreateBookingCommand command = commandFor(service, "Ana");
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<Booking> first = executor.submit(() -> createAfter(start, command, "key-a"));
            Future<Booking> second = executor.submit(() -> createAfter(start, command, "key-b"));
            start.countDown();

            int successes = 0;
            int overlapErrors = 0;
            for (Future<Booking> future : List.of(first, second)) {
                try {
                    future.get(20, TimeUnit.SECONDS);
                    successes++;
                } catch (ExecutionException exception) {
                    Throwable cause = exception.getCause();
                    assertThat(cause).isInstanceOf(DomainRuleViolationException.class);
                    assertThat(((DomainRuleViolationException) cause).getCode())
                            .isEqualTo("BOOKING_OVERLAP");
                    overlapErrors++;
                }
            }

            assertThat(successes).isEqualTo(1);
            assertThat(overlapErrors).isEqualTo(1);
            assertThat(bookingRepository.count()).isEqualTo(1);
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void reusingKeyWithDifferentRequestIsRejected() {
        BusinessService service = givenServiceAndHours();
        CreateBookingCommand original = commandFor(service, "Ana");
        bookingApplicationService.create(original, "reused-key");

        CreateBookingCommand changed = commandFor(service, "Bea");

        assertThatThrownBy(() -> bookingApplicationService.create(changed, "reused-key"))
                .isInstanceOf(DomainRuleViolationException.class)
                .extracting(exception -> ((DomainRuleViolationException) exception).getCode())
                .isEqualTo("IDEMPOTENCY_KEY_REUSED");
        assertThat(bookingRepository.count()).isEqualTo(1);
    }

    private BusinessService givenServiceAndHours() {
        BusinessService service = serviceRepository.saveAndFlush(new BusinessService("Corte", 30));
        businessHoursRepository.saveAndFlush(
                new BusinessHours(4, false, LocalTime.of(9, 0), LocalTime.of(18, 0))
        );
        return service;
    }

    private CreateBookingCommand commandFor(BusinessService service, String customer) {
        return new CreateBookingCommand(service.getId(), customer, null, FUTURE_START);
    }

    private Booking createAfter(
            CountDownLatch start,
            CreateBookingCommand command,
            String idempotencyKey
    ) throws InterruptedException {
        start.await();
        return bookingApplicationService.create(command, idempotencyKey);
    }
}
