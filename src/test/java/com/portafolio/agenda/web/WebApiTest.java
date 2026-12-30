package com.portafolio.agenda.web;

import com.portafolio.agenda.application.service.BookingApplicationService;
import com.portafolio.agenda.application.service.BusinessHoursApplicationService;
import com.portafolio.agenda.application.service.BusinessServiceApplicationService;
import com.portafolio.agenda.domain.DomainRuleViolationException;
import com.portafolio.agenda.domain.service.BusinessService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {
        ServiceController.class,
        BusinessHoursController.class,
        BookingController.class
})
@Import({WebConfiguration.class, GlobalExceptionHandler.class})
class WebApiTest {

    private static final UUID SERVICE_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BusinessServiceApplicationService serviceApplicationService;

    @MockitoBean
    private BusinessHoursApplicationService businessHoursApplicationService;

    @MockitoBean
    private BookingApplicationService bookingApplicationService;

    @Test
    void createsServiceAndReturns201() throws Exception {
        BusinessService service = new BusinessService("Corte", 30);
        when(serviceApplicationService.create(any())).thenReturn(service);

        mockMvc.perform(post("/api/services")
                        .contentType("application/json")
                        .content("""
                                {"name":"Corte","durationMinutes":30}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().exists("X-Trace-Id"))
                .andExpect(jsonPath("$.name").value("Corte"))
                .andExpect(jsonPath("$.durationMinutes").value(30))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void rejectsInvalidServiceRequestWithTraceable400() throws Exception {
        mockMvc.perform(post("/api/services")
                        .header("X-Trace-Id", "test-trace-001")
                        .contentType("application/json")
                        .content("""
                                {"name":"","durationMinutes":0}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(header().string("X-Trace-Id", "test-trace-001"))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.traceId").value("test-trace-001"));
    }

    @Test
    void translatesBusinessConflictTo409() throws Exception {
        when(bookingApplicationService.create(any(), nullable(String.class)))
                .thenThrow(new DomainRuleViolationException(
                        "BOOKING_OVERLAP",
                        "El servicio ya tiene una reserva en ese horario"
                ));

        mockMvc.perform(post("/api/bookings")
                        .contentType("application/json")
                        .content("""
                                {
                                  "serviceId":"11111111-1111-1111-1111-111111111111",
                                  "customerName":"Ana",
                                  "startsAt":"2026-01-15T13:00:00Z"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("BOOKING_OVERLAP"))
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void rejectsDayOutsideIsoRange() throws Exception {
        mockMvc.perform(put("/api/business-hours/8")
                        .contentType("application/json")
                        .content("""
                                {"closed":true}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }
}
