package com.aegis.incident.contract;

import com.aegis.incident.api.IncidentController;
import com.aegis.incident.api.IncidentRequests;
import com.aegis.incident.api.IncidentView;
import com.aegis.incident.domain.IncidentSeverity;
import com.aegis.incident.domain.IncidentStatus;
import com.aegis.incident.service.IncidentService;
import io.restassured.module.mockmvc.RestAssuredMockMvc;
import org.junit.jupiter.api.BeforeEach;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public abstract class IncidentContractBase {
    private static final Instant CONTRACT_TIME = Instant.parse("2026-11-29T00:00:00Z");
    private static final IncidentView CONTRACT_INCIDENT = new IncidentView(42L, "Riverside flood",
            "Rising water near homes", "FLOOD", "North Bridge", IncidentSeverity.HIGH,
            IncidentStatus.REPORTED, "Control Room", CONTRACT_TIME, CONTRACT_TIME);

    @BeforeEach
    protected void setUpIncidentContractEndpoint() {
        IncidentService service = mock(IncidentService.class);
        when(service.get(42L)).thenReturn(CONTRACT_INCIDENT);
        when(service.create(any(IncidentRequests.IncidentForm.class))).thenReturn(CONTRACT_INCIDENT);
        RestAssuredMockMvc.standaloneSetup(new IncidentController(service));
    }
}
