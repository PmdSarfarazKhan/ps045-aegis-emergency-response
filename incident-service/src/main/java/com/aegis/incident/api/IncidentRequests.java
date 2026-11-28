package com.aegis.incident.api;

import com.aegis.incident.domain.IncidentSeverity;
import com.aegis.incident.domain.IncidentStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class IncidentRequests {
    private IncidentRequests() { }

    public record IncidentForm(@NotBlank @Size(max = 120) String title,
                               @NotBlank @Size(max = 2000) String description,
                               @NotBlank @Size(max = 60) String category,
                               @NotBlank @Size(max = 180) String location,
                               @NotNull IncidentSeverity severity,
                               @NotBlank @Size(max = 80) String reporterName) { }

    public record StatusUpdate(@NotNull IncidentStatus status) { }
}
