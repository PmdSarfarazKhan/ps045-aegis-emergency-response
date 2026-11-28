package com.aegis.response.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.UUID;

public final class ServiceContracts {
    private ServiceContracts() { }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record IncidentSnapshot(Long id, String status) { }
    public record IncidentStatusUpdate(String status) { }
    public record ResourceAllocationRequest(int quantity) { }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ResourceAllocationResult(Long resourceId, UUID allocationReference, int allocatedQuantity, int remainingAvailable) { }
    public record ResourceReleaseRequest(UUID allocationReference) { }
}
