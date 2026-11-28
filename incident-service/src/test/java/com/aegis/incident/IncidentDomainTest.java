package com.aegis.incident;

import com.aegis.incident.domain.Incident;
import com.aegis.incident.domain.IncidentSeverity;
import com.aegis.incident.domain.IncidentStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class IncidentDomainTest {
    @Test
    void newIncidentStartsReportedAndStatusChangeUpdatesItsTimestamp() {
        Incident incident = new Incident("Flood", "Rising water", "FLOOD", "North Bridge",
                IncidentSeverity.HIGH, "Control Room");

        assertEquals(IncidentStatus.REPORTED, incident.getStatus());
        assertNotNull(incident.getCreatedAt());

        incident.changeStatus(IncidentStatus.CONFIRMED);

        assertEquals(IncidentStatus.CONFIRMED, incident.getStatus());
        assertNotNull(incident.getUpdatedAt());
    }

    @Test
    void updateReplacesEditableIncidentDetails() {
        Incident incident = new Incident("Flood", "Initial report", "FLOOD", "North Bridge",
                IncidentSeverity.HIGH, "Control Room");

        incident.update("Flood verified", "Water is rising", "FLOOD", "North Bridge",
                IncidentSeverity.CRITICAL, "Field Team");

        assertEquals("Flood verified", incident.getTitle());
        assertEquals("Water is rising", incident.getDescription());
        assertEquals(IncidentSeverity.CRITICAL, incident.getSeverity());
        assertEquals("Field Team", incident.getReporterName());
    }
}
