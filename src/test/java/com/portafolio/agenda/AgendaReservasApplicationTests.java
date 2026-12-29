package com.portafolio.agenda;

import com.portafolio.agenda.persistence.BookingAuditRepository;
import com.portafolio.agenda.persistence.BookingRepository;
import com.portafolio.agenda.persistence.BusinessHoursRepository;
import com.portafolio.agenda.persistence.BusinessServiceRepository;
import com.portafolio.agenda.persistence.IdempotencyKeyRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = {
                "spring.autoconfigure.exclude="
                        + "org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration,"
                        + "org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration,"
                        + "org.springframework.boot.autoconfigure.flyway.FlywayAutoConfiguration"
        }
)
class AgendaReservasApplicationTests {

    @MockitoBean
    private BusinessServiceRepository businessServiceRepository;

    @MockitoBean
    private BusinessHoursRepository businessHoursRepository;

    @MockitoBean
    private BookingRepository bookingRepository;

    @MockitoBean
    private BookingAuditRepository bookingAuditRepository;

    @MockitoBean
    private IdempotencyKeyRepository idempotencyKeyRepository;

    @MockitoBean
    private EntityManager entityManager;

    @Test
    void contextLoads() {
    }
}
