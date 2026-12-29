package com.portafolio.agenda.application.service;

import com.portafolio.agenda.application.command.ConfigureBusinessHoursCommand;
import com.portafolio.agenda.domain.schedule.BusinessHours;
import com.portafolio.agenda.persistence.BusinessHoursRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class BusinessHoursApplicationService {

    private final BusinessHoursRepository businessHoursRepository;

    public BusinessHoursApplicationService(BusinessHoursRepository businessHoursRepository) {
        this.businessHoursRepository = businessHoursRepository;
    }

    @Transactional(readOnly = true)
    public List<BusinessHours> list() {
        return businessHoursRepository.findAll();
    }

    @Transactional
    public BusinessHours configure(int dayOfWeek, ConfigureBusinessHoursCommand command) {
        BusinessHours hours = businessHoursRepository.findById(dayOfWeek)
                .orElseGet(() -> new BusinessHours(dayOfWeek, true, null, null));
        hours.configure(command.closed(), command.opensAt(), command.closesAt());
        return businessHoursRepository.saveAndFlush(hours);
    }
}
