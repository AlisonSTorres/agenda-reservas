package com.portafolio.agenda.persistence;

import com.portafolio.agenda.domain.schedule.BusinessHours;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BusinessHoursRepository extends JpaRepository<BusinessHours, Integer> {
}
