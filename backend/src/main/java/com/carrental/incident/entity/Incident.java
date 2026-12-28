package com.carrental.incident.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/** Sự cố trong chuyến đi, do khách (JWT) hoặc tài xế (Magic Link) báo. */
@Entity
@Table(name = "incidents", indexes = {
        @Index(name = "idx_incidents_booking", columnList = "booking_id"),
        @Index(name = "idx_incidents_status", columnList = "status")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Incident {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(name = "booking_id", nullable = false)
    Long bookingId;

    /** CUSTOMER → reporterId là users.id; DRIVER → reporterId là drivers.id */
    @Column(name = "reporter_role", nullable = false, length = 20)
    String reporterRole;

    @Column(name = "reporter_id", nullable = false)
    Long reporterId;

    @Enumerated(EnumType.STRING)
    @Column(name = "incident_type", nullable = false, length = 30)
    IncidentType type;

    @Column(nullable = false, columnDefinition = "TEXT")
    String description;

    @Column(length = 255)
    String location;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    IncidentStatus status = IncidentStatus.OPEN;

    @Column(name = "resolution_note", columnDefinition = "TEXT")
    String resolutionNote;

    @Column(name = "resolved_by")
    Long resolvedBy;

    @Column(name = "resolved_at")
    LocalDateTime resolvedAt;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    LocalDateTime createdAt;
}
