package com.aegis.resource.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "resource_allocations")
public class ResourceAllocation {
    @Id
    private UUID id;
    @Column(nullable = false)
    private Long resourceId;
    @Column(nullable = false)
    private int quantity;
    @Column(nullable = false)
    private boolean active = true;
    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
    private Instant releasedAt;

    protected ResourceAllocation() { }

    public ResourceAllocation(UUID id, Long resourceId, int quantity) {
        this.id = id;
        this.resourceId = resourceId;
        this.quantity = quantity;
    }

    public void markReleased() {
        if (!active) throw new IllegalStateException("This allocation has already been released.");
        active = false;
        releasedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public Long getResourceId() { return resourceId; }
    public int getQuantity() { return quantity; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getReleasedAt() { return releasedAt; }
}
