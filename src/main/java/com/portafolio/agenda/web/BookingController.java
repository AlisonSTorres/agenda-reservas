package com.portafolio.agenda.web;

import com.portafolio.agenda.application.command.BookingSearchQuery;
import com.portafolio.agenda.application.command.CancelBookingCommand;
import com.portafolio.agenda.application.command.CreateBookingCommand;
import com.portafolio.agenda.application.command.RescheduleBookingCommand;
import com.portafolio.agenda.application.service.BookingApplicationService;
import com.portafolio.agenda.domain.booking.BookingStatus;
import com.portafolio.agenda.web.dto.AuditEventResponse;
import com.portafolio.agenda.web.dto.BookingResponse;
import com.portafolio.agenda.web.dto.CancelBookingRequest;
import com.portafolio.agenda.web.dto.CreateBookingRequest;
import com.portafolio.agenda.web.dto.RescheduleBookingRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/bookings")
@Validated
public class BookingController {

    private final BookingApplicationService bookingApplicationService;
    private final ZoneId businessZone;

    public BookingController(
            BookingApplicationService bookingApplicationService,
            @Value("${app.timezone:America/Santiago}") String timezone
    ) {
        this.bookingApplicationService = bookingApplicationService;
        this.businessZone = ZoneId.of(timezone);
    }

    @GetMapping
    public List<BookingResponse> search(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String customer,
            @RequestParam(required = false) BookingStatus status
    ) {
        return bookingApplicationService.search(new BookingSearchQuery(
                        date == null ? null : date.atStartOfDay(businessZone).toInstant(),
                        date == null ? null : date.plusDays(1).atStartOfDay(businessZone).toInstant(),
                        customer,
                        status
                )).stream()
                .map(BookingResponse::from)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse create(
            @RequestHeader(value = "Idempotency-Key", required = false)
            @Size(max = 120, message = "Idempotency-Key no puede superar 120 caracteres")
            String idempotencyKey,
            @Valid @RequestBody CreateBookingRequest request
    ) {
        return BookingResponse.from(bookingApplicationService.create(new CreateBookingCommand(
                request.serviceId(),
                request.customerName(),
                request.customerContact(),
                request.startsAt()
        ), idempotencyKey));
    }

    @GetMapping("/{bookingId}")
    public BookingResponse find(@PathVariable UUID bookingId) {
        return BookingResponse.from(bookingApplicationService.find(bookingId));
    }

    @PatchMapping("/{bookingId}/reschedule")
    public BookingResponse reschedule(
            @PathVariable UUID bookingId,
            @Valid @RequestBody RescheduleBookingRequest request
    ) {
        return BookingResponse.from(bookingApplicationService.reschedule(
                bookingId,
                new RescheduleBookingCommand(request.startsAt())
        ));
    }

    @PostMapping("/{bookingId}/cancel")
    public BookingResponse cancel(
            @PathVariable UUID bookingId,
            @Valid @RequestBody(required = false) CancelBookingRequest request
    ) {
        return BookingResponse.from(bookingApplicationService.cancel(
                bookingId,
                new CancelBookingCommand(request == null ? null : request.reason())
        ));
    }

    @PostMapping("/{bookingId}/complete")
    public BookingResponse complete(@PathVariable UUID bookingId) {
        return BookingResponse.from(bookingApplicationService.complete(bookingId));
    }

    @PostMapping("/{bookingId}/no-show")
    public BookingResponse noShow(@PathVariable UUID bookingId) {
        return BookingResponse.from(bookingApplicationService.noShow(bookingId));
    }

    @GetMapping("/{bookingId}/history")
    public List<AuditEventResponse> history(@PathVariable UUID bookingId) {
        return bookingApplicationService.history(bookingId).stream()
                .map(AuditEventResponse::from)
                .toList();
    }
}
