package com.portafolio.agenda.application.service;

import com.portafolio.agenda.application.command.CreateServiceCommand;
import com.portafolio.agenda.domain.DomainRuleViolationException;
import com.portafolio.agenda.domain.service.BusinessService;
import com.portafolio.agenda.persistence.BusinessServiceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BusinessServiceApplicationServiceTest {

    @Mock
    private BusinessServiceRepository repository;

    @Test
    void rejectsDuplicatedServiceName() {
        when(repository.existsByNameIgnoreCase("Corte clásico")).thenReturn(true);
        BusinessServiceApplicationService applicationService = new BusinessServiceApplicationService(repository);

        assertThatThrownBy(() -> applicationService.create(new CreateServiceCommand("Corte clásico", 30)))
                .isInstanceOf(DomainRuleViolationException.class)
                .extracting(exception -> ((DomainRuleViolationException) exception).getCode())
                .isEqualTo("SERVICE_NAME_EXISTS");

        verify(repository, never()).saveAndFlush(any(BusinessService.class));
    }
}
