package com.aegis.incident.api;

import com.aegis.incident.domain.Incident;
import com.aegis.incident.domain.IncidentSeverity;
import com.aegis.incident.domain.IncidentStatus;

import java.time.Instant;

public record IncidentView(Long id, String title, String description, String category,
                           String location, IncidentSeverity severity, IncidentStatus status,
                           String reporterName, Instant createdAt, Instant updatedAt) {
    public static IncidentView from(Incident incident) {
        return new IncidentView(incident.getId(), incident.getTitle(), incident.getDescription(),
                incident.getCategory(), incident.getLocation(), incident.getSeverity(), incident.getStatus(),
                incident.getReporterName(), incident.getCreatedAt(), incident.getUpdatedAt());
    }
}
