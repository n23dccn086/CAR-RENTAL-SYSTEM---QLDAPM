package com.carrental.incident.repository;

import com.carrental.incident.entity.Incident;
import com.carrental.incident.entity.IncidentStatus;
import com.carrental.incident.entity.IncidentType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface IncidentRepository extends JpaRepository<Incident, Long> {

    List<Incident> findByBookingIdOrderByCreatedAtDesc(Long bookingId);

    boolean existsByBookingIdAndReporterRoleAndTypeAndStatus(
            Long bookingId, String reporterRole, IncidentType type, IncidentStatus status);
}
