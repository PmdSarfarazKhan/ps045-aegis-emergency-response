package com.aegis.response.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "response_workflows")
public class ResponseRecord {
    private static final Map<ResponseStatus, Set<ResponseStatus>> TRANSITIONS = Map.of(
            ResponseStatus.DISPATCHED, Set.of(ResponseStatus.EN_ROUTE, ResponseStatus.CANCELLED),
            ResponseStatus.EN_ROUTE, Set.of(ResponseStatus.ON_SCENE, ResponseStatus.CANCELLED),
            ResponseStatus.ON_SCENE, Set.of(ResponseStatus.COMPLETED, ResponseStatus.CANCELLED),
            ResponseStatus.COMPLETED, Set.of(),
            ResponseStatus.CANCELLED, Set.of());

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private Long incidentId;
    @Column(nullable = false)
    private Long resourceId;
    @Column(nullable = false)
    private int quantity;
    @Column(nullable = false)
    private UUID allocationReference;
    @Column(nullable = false, length = 80)
    private String responderName;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private ResponseStatus status = ResponseStatus.DISPATCHED;
    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
    @Column(nullable = false)
    private Instant updatedAt = Instant.now();
    @Version
    private Long version;

    protected ResponseRecord() { }

    public ResponseRecord(Long incidentId, Long resourceId, int quantity, UUID allocationReference, String responderName) {
        this.incidentId = incidentId;
        this.resourceId = resourceId;
        this.quantity = quantity;
        this.allocationReference = allocationReference;
        this.responderName = responderName;
    }

    public void transitionTo(ResponseStatus next) {
        if (!TRANSITIONS.get(status).contains(next)) {
            throw new IllegalArgumentException("Invalid response status transition: " + status + " -> " + next + ".");
        }
        status = next;
        updatedAt = Instant.now();
    }

    public boolean isTerminal() { return status == ResponseStatus.COMPLETED || status == ResponseStatus.CANCELLED; }
    public Long getId() { return id; }
    public Long getIncidentId() { return incidentId; }
    public Long getResourceId() { return resourceId; }
    public int getQuantity() { return quantity; }
    public UUID getAllocationReference() { return allocationReference; }
    public String getResponderName() { return responderName; }
    public ResponseStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
