package com.portafolio.agenda.application.service;

import com.portafolio.agenda.application.ResourceNotFoundException;
import com.portafolio.agenda.application.IdempotencyRequestHasher;
import com.portafolio.agenda.application.command.BookingSearchQuery;
import com.portafolio.agenda.application.command.CancelBookingCommand;
import com.portafolio.agenda.application.command.CreateBookingCommand;
import com.portafolio.agenda.application.command.RescheduleBookingCommand;
import com.portafolio.agenda.domain.DomainRuleViolationException;
import com.portafolio.agenda.domain.booking.AuditAction;
import com.portafolio.agenda.domain.booking.Booking;
import com.portafolio.agenda.domain.booking.BookingAudit;
import com.portafolio.agenda.domain.booking.BookingStatus;
import com.portafolio.agenda.domain.idempotency.IdempotencyKey;
import com.portafolio.agenda.domain.schedule.BusinessHours;
import com.portafolio.agenda.domain.service.BusinessService;
import com.portafolio.agenda.persistence.BookingAuditRepository;
import com.portafolio.agenda.persistence.BookingRepository;
import com.portafolio.agenda.persistence.BusinessHoursRepository;
import com.portafolio.agenda.persistence.BusinessServiceRepository;
import com.portafolio.agenda.persistence.IdempotencyKeyRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.Predicate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class BookingApplicationService {

    private static final String DEMO_ACTOR = "admin-demo";
    private static final long IDEMPOTENCY_TTL_HOURS = 24;
    private static final Pattern BOOKING_ID_PATTERN = Pattern.compile(
            "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[1-5][0-9a-fA-F]{3}-[89abAB][0-9a-fA-F]{3}-[0-9a-fA-F]{12}"
    );

    private final BusinessServiceRepository serviceRepository;
    private final BusinessHoursRepository businessHoursRepository;
    private final BookingRepository bookingRepository;
    private final BookingAuditRepository auditRepository;
    private final IdempotencyKeyRepository idempotencyKeyRepository;
    private final Clock clock;
    private final ZoneId businessZone;

    private final EntityManager entityManager;

    public BookingApplicationService(
            BusinessServiceRepository serviceRepository,
            BusinessHoursRepository businessHoursRepository,
            BookingRepository bookingRepository,
            BookingAuditRepository auditRepository,
            IdempotencyKeyRepository idempotencyKeyRepository,
            EntityManager entityManager,
            Clock clock,
            @Value("${app.timezone:America/Santiago}") String timezone
    ) {
        this.serviceRepository = serviceRepository;
        this.businessHoursRepository = businessHoursRepository;
        this.bookingRepository = bookingRepository;
        this.auditRepository = auditRepository;
        this.idempotencyKeyRepository = idempotencyKeyRepository;
        this.entityManager = entityManager;
        this.clock = clock;
        this.businessZone = ZoneId.of(timezone);
    }

    @Transactional
    public Booking create(CreateBookingCommand command) {
        return create(command, null);
    }

    @Transactional
    public Booking create(CreateBookingCommand command, String idempotencyKey) {
        String normalizedKey = normalizeIdempotencyKey(idempotencyKey);
        String requestHash = normalizedKey == null ? null : IdempotencyRequestHasher.hash(command);
        if (normalizedKey != null) {
            lockIdempotencyKey(normalizedKey);
            Booking replay = findReplay(normalizedKey, requestHash);
            if (replay != null) {
                return replay;
            }
        }

        Booking booking = createBooking(command);
        if (normalizedKey != null) {
            Instant now = clock.instant();
            idempotencyKeyRepository.saveAndFlush(new IdempotencyKey(
                    normalizedKey,
                    requestHash,
                    201,
                    "{\"bookingId\":\"" + booking.getId() + "\"}",
                    now,
                    now.plus(IDEMPOTENCY_TTL_HOURS, ChronoUnit.HOURS)
            ));
        }
        return booking;
    }

    private Booking createBooking(CreateBookingCommand command) {
        BusinessService service = findService(command.serviceId());
        ensureServiceActive(service);
        Instant startsAt = requiredInstant(command.startsAt());
        Instant endsAt = startsAt.plus(service.getDurationMinutes(), ChronoUnit.MINUTES);

        validateNotInPast(startsAt);
        validateBusinessHours(startsAt, endsAt);
        lockBookingSlot(service.getId(), startsAt, endsAt);
        ensureNoOverlap(service, startsAt, endsAt, null);

        try {
            Booking booking = bookingRepository.saveAndFlush(new Booking(
                    service,
                    command.customerName(),
                    command.customerContact(),
                    startsAt,
                    endsAt
            ));
            auditRepository.saveAndFlush(BookingAudit.created(booking, DEMO_ACTOR));
            return booking;
        } catch (DataIntegrityViolationException exception) {
            throw translateOverlap(exception);
        }
    }

    private String normalizeIdempotencyKey(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim();
        if (normalized.isEmpty() || normalized.length() > 120) {
            throw new DomainRuleViolationException(
                    "INVALID_IDEMPOTENCY_KEY",
                    "Idempotency-Key debe tener entre 1 y 120 caracteres"
            );
        }
        return normalized;
    }

    private void lockIdempotencyKey(String key) {
        acquireAdvisoryLock(key);
    }

    private void lockBookingSlot(UUID serviceId, Instant startsAt, Instant endsAt) {
        acquireAdvisoryLock(serviceId + "|" + startsAt + "|" + endsAt);
    }

    private void acquireAdvisoryLock(String lockKey) {
        entityManager.createNativeQuery(
                        "select pg_advisory_xact_lock(hashtextextended(:key, 0))"
                )
                .setParameter("key", lockKey)
                .getSingleResult();
    }

    private Booking findReplay(String key, String requestHash) {
        return idempotencyKeyRepository.findById(key)
                .map(record -> {
                    if (!record.getExpiresAt().isAfter(clock.instant())) {
                        idempotencyKeyRepository.delete(record);
                        idempotencyKeyRepository.flush();
                        return null;
                    }
                    if (!record.getRequestHash().equals(requestHash)) {
                        throw new DomainRuleViolationException(
                                "IDEMPOTENCY_KEY_REUSED",
                                "La Idempotency-Key ya fue usada con datos diferentes"
                        );
                    }
                    UUID bookingId = extractBookingId(record.getResponseBody());
                    return bookingRepository.findById(bookingId)
                            .orElseThrow(() -> new ResourceNotFoundException("reserva idempotente", bookingId));
                })
                .orElse(null);
    }

    private UUID extractBookingId(String responseBody) {
        Matcher matcher = BOOKING_ID_PATTERN.matcher(responseBody);
        if (!matcher.find()) {
            throw new DomainRuleViolationException(
                    "INVALID_IDEMPOTENCY_RECORD",
                    "El registro de idempotencia no tiene un formato válido"
            );
        }
        try {
            return UUID.fromString(matcher.group());
        } catch (IllegalArgumentException exception) {
            throw new DomainRuleViolationException(
                    "INVALID_IDEMPOTENCY_RECORD",
                    "El registro de idempotencia no tiene una reserva válida"
            );
        }
    }

    @Transactional(readOnly = true)
    public Booking find(UUID bookingId) {
        return bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("reserva", bookingId));
    }

    @Transactional(readOnly = true)
    public List<Booking> search(BookingSearchQuery query) {
        String customer = query.customer() == null ? null : query.customer().trim();
        customer = customer == null || customer.isEmpty() ? null : customer;
        String normalizedCustomer = customer == null ? null : customer.toLowerCase(Locale.ROOT);
        Specification<Booking> specification = (root, criteriaQuery, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (query.from() != null) {
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("startsAt"), query.from()));
            }
            if (query.to() != null) {
                predicates.add(criteriaBuilder.lessThan(root.get("startsAt"), query.to()));
            }
            if (normalizedCustomer != null) {
                predicates.add(criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("customerName")),
                        "%" + normalizedCustomer + "%"
                ));
            }
            if (query.status() != null) {
                predicates.add(criteriaBuilder.equal(root.get("status"), query.status()));
            }
            if (criteriaQuery != null
                    && criteriaQuery.getResultType() != Long.class
                    && criteriaQuery.getResultType() != long.class) {
                root.fetch("service");
                criteriaQuery.distinct(true);
                criteriaQuery.orderBy(criteriaBuilder.asc(root.get("startsAt")));
            }
            return criteriaBuilder.and(predicates.toArray(Predicate[]::new));
        };
        return bookingRepository.findAll(specification);
    }

    @Transactional
    public Booking reschedule(UUID bookingId, RescheduleBookingCommand command) {
        Booking booking = find(bookingId);
        ensureServiceActive(booking.getService());
        Instant startsAt = requiredInstant(command.startsAt());
        Instant endsAt = startsAt.plus(booking.getService().getDurationMinutes(), ChronoUnit.MINUTES);

        validateNotInPast(startsAt);
        validateBusinessHours(startsAt, endsAt);
        ensureNoOverlap(booking.getService(), startsAt, endsAt, booking.getId());

        Instant previousStartsAt = booking.getStartsAt();
        try {
            booking.reschedule(startsAt, endsAt);
            bookingRepository.saveAndFlush(booking);
            auditRepository.saveAndFlush(BookingAudit.rescheduled(
                    booking,
                    previousStartsAt,
                    startsAt,
                    DEMO_ACTOR
            ));
            return booking;
        } catch (DataIntegrityViolationException exception) {
            throw translateOverlap(exception);
        }
    }

    @Transactional
    public Booking cancel(UUID bookingId, CancelBookingCommand command) {
        Booking booking = find(bookingId);
        BookingStatus previousStatus = booking.getStatus();
        boolean changed = booking.cancel();
        if (!changed) {
            return booking;
        }
        bookingRepository.saveAndFlush(booking);
        auditRepository.saveAndFlush(BookingAudit.statusChanged(
                booking,
                AuditAction.BOOKING_CANCELLED,
                previousStatus,
                booking.getStatus(),
                DEMO_ACTOR,
                command.reason()
        ));
        return booking;
    }

    @Transactional
    public Booking complete(UUID bookingId) {
        return changeStatus(bookingId, AuditAction.BOOKING_COMPLETED, Booking::complete);
    }

    @Transactional
    public Booking noShow(UUID bookingId) {
        return changeStatus(bookingId, AuditAction.BOOKING_NO_SHOW, Booking::markNoShow);
    }

    @Transactional(readOnly = true)
    public List<BookingAudit> history(UUID bookingId) {
        find(bookingId);
        return auditRepository.findByBooking_IdOrderByOccurredAtAsc(bookingId);
    }

    private Booking changeStatus(UUID bookingId, AuditAction action, StatusChange change) {
        Booking booking = find(bookingId);
        BookingStatus previousStatus = booking.getStatus();
        change.apply(booking);
        bookingRepository.saveAndFlush(booking);
        auditRepository.saveAndFlush(BookingAudit.statusChanged(
                booking,
                action,
                previousStatus,
                booking.getStatus(),
                DEMO_ACTOR,
                null
        ));
        return booking;
    }

    private BusinessService findService(UUID serviceId) {
        if (serviceId == null) {
            throw new DomainRuleViolationException("SERVICE_REQUIRED", "El servicio es obligatorio");
        }
        return serviceRepository.findById(serviceId)
                .orElseThrow(() -> new ResourceNotFoundException("servicio", serviceId));
    }

    private void ensureServiceActive(BusinessService service) {
        if (!service.isActive()) {
            throw new DomainRuleViolationException(
                    "SERVICE_INACTIVE",
                    "El servicio no acepta nuevas reservas"
            );
        }
    }

    private Instant requiredInstant(Instant value) {
        if (value == null) {
            throw new DomainRuleViolationException("START_TIME_REQUIRED", "La fecha de inicio es obligatoria");
        }
        return value;
    }

    private void validateNotInPast(Instant startsAt) {
        if (startsAt.isBefore(clock.instant())) {
            throw new DomainRuleViolationException(
                    "BOOKING_IN_PAST",
                    "No se puede reservar en el pasado"
            );
        }
    }

    private void validateBusinessHours(Instant startsAt, Instant endsAt) {
        ZonedDateTime localStart = startsAt.atZone(businessZone);
        ZonedDateTime localEnd = endsAt.atZone(businessZone);
        LocalDate startDate = localStart.toLocalDate();
        if (!startDate.equals(localEnd.toLocalDate())) {
            throw outsideBusinessHours();
        }

        BusinessHours hours = businessHoursRepository.findById(localStart.getDayOfWeek().getValue())
                .orElseThrow(this::outsideBusinessHours);
        if (hours.isClosed()) {
            throw outsideBusinessHours();
        }

        LocalTime startTime = localStart.toLocalTime();
        LocalTime endTime = localEnd.toLocalTime();
        if (startTime.isBefore(hours.getOpensAt()) || endTime.isAfter(hours.getClosesAt())) {
            throw outsideBusinessHours();
        }
    }

    private DomainRuleViolationException outsideBusinessHours() {
        return new DomainRuleViolationException(
                "OUTSIDE_BUSINESS_HOURS",
                "La reserva debe estar completamente dentro del horario de atención"
        );
    }

    private void ensureNoOverlap(
            BusinessService service,
            Instant startsAt,
            Instant endsAt,
            UUID excludedBookingId
    ) {
        if (!bookingRepository.findConfirmedOverlaps(
                service.getId(),
                startsAt,
                endsAt,
                excludedBookingId
        ).isEmpty()) {
            throw new DomainRuleViolationException(
                    "BOOKING_OVERLAP",
                    "El servicio ya tiene una reserva en ese horario"
            );
        }
    }

    private DomainRuleViolationException translateOverlap(DataIntegrityViolationException exception) {
        String message = exception.getMessage();
        if (message != null && message.contains("bookings_no_confirmed_overlap")) {
            return new DomainRuleViolationException(
                    "BOOKING_OVERLAP",
                    "El servicio ya tiene una reserva en ese horario"
            );
        }
        throw exception;
    }

    @FunctionalInterface
    private interface StatusChange {
        void apply(Booking booking);
    }
}
