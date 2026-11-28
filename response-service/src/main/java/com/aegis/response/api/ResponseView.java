package com.aegis.response.api;

import com.aegis.response.domain.ResponseRecord;
import com.aegis.response.domain.ResponseStatus;

import java.time.Instant;

public record ResponseView(Long id, Long incidentId, Long resourceId, int quantity,
                           String responderName, ResponseStatus status, Instant createdAt, Instant updatedAt) {
    public static ResponseView from(ResponseRecord response) {
        return new ResponseView(response.getId(), response.getIncidentId(), response.getResourceId(),
                response.getQuantity(), response.getResponderName(), response.getStatus(),
                response.getCreatedAt(), response.getUpdatedAt());
    }
}
