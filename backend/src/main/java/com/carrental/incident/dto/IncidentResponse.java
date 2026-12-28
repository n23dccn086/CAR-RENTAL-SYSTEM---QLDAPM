package com.carrental.incident.dto;

import com.carrental.incident.entity.Incident;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class IncidentResponse {

    Long id;
    Long bookingId;
    String reporterRole;
    String type;
    String typeLabel;
    String description;
    String location;
    String status;
    String resolutionNote;
    LocalDateTime resolvedAt;
    LocalDateTime createdAt;

    public static IncidentResponse from(Incident i) {
        return IncidentResponse.builder()
                .id(i.getId())
                .bookingId(i.getBookingId())
                .reporterRole(i.getReporterRole())
                .type(i.getType().name())
                .typeLabel(i.getType().getDescription())
                .description(i.getDescription())
                .location(i.getLocation())
                .status(i.getStatus().name())
                .resolutionNote(i.getResolutionNote())
                .resolvedAt(i.getResolvedAt())
                .createdAt(i.getCreatedAt())
                .build();
    }
}
