package com.aegis.response;

import com.aegis.response.client.ServiceContracts;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ServiceContractTest {
    private final ObjectMapper json = new ObjectMapper();

    @Test
    void responseConsumerSendsIncidentStatusWithTheExpectedWireField() throws Exception {
        String body = json.writeValueAsString(new ServiceContracts.IncidentStatusUpdate("RESOLVED"));

        assertEquals("{\"status\":\"RESOLVED\"}", body);
    }

    @Test
    void responseConsumerReadsIncidentIdAndStatusAndIgnoresProviderAdditions() throws Exception {
        ServiceContracts.IncidentSnapshot incident = json.readValue(
                "{\"id\":42,\"status\":\"REPORTED\",\"title\":\"Riverside flood\"}",
                ServiceContracts.IncidentSnapshot.class);

        assertEquals(42L, incident.id());
        assertEquals("REPORTED", incident.status());
    }

    @Test
    void responseConsumerUsesTheResourceAllocationAndReleaseWireFields() throws Exception {
        String allocation = json.writeValueAsString(new ServiceContracts.ResourceAllocationRequest(2));
        UUID reference = UUID.fromString("11111111-1111-4111-8111-111111111111");
        String release = json.writeValueAsString(new ServiceContracts.ResourceReleaseRequest(reference));
        ServiceContracts.ResourceAllocationResult result = json.readValue(
                "{\"resourceId\":21,\"allocationReference\":\"" + reference
                        + "\",\"allocatedQuantity\":2,\"remainingAvailable\":1}",
                ServiceContracts.ResourceAllocationResult.class);

        assertEquals("{\"quantity\":2}", allocation);
        assertEquals("{\"allocationReference\":\"" + reference + "\"}", release);
        assertEquals(21L, result.resourceId());
        assertEquals(reference, result.allocationReference());
        assertEquals(2, result.allocatedQuantity());
        assertEquals(1, result.remainingAvailable());
    }
}
