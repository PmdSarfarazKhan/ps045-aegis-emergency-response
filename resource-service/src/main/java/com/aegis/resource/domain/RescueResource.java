package com.aegis.resource.domain;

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

@Entity
@Table(name = "rescue_resources")
public class RescueResource {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 120)
    private String name;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 24)
    private ResourceCategory category;
    @Column(length = 1000)
    private String description;
    @Column(nullable = false, length = 120)
    private String deploymentZone;
    @Column(nullable = false)
    private int totalQuantity;
    @Column(nullable = false)
    private int availableQuantity;
    @Column(nullable = false)
    private boolean active = true;
    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
    @Column(nullable = false)
    private Instant updatedAt = Instant.now();
    @Version
    private Long version;

    protected RescueResource() { }

    public RescueResource(String name, ResourceCategory category, String description, String deploymentZone, int quantity) {
        this.name = name;
        this.category = category;
        this.description = description;
        this.deploymentZone = deploymentZone;
        this.totalQuantity = quantity;
        this.availableQuantity = quantity;
    }

    public void update(String name, ResourceCategory category, String description, String deploymentZone, int newTotal) {
        int allocated = totalQuantity - availableQuantity;
        if (newTotal < allocated) {
            throw new IllegalArgumentException("Total quantity cannot be lower than units already allocated (" + allocated + ").");
        }
        this.name = name;
        this.category = category;
        this.description = description;
        this.deploymentZone = deploymentZone;
        this.availableQuantity = newTotal - allocated;
        this.totalQuantity = newTotal;
        this.updatedAt = Instant.now();
    }

    public void allocate(int quantity) {
        if (!active) throw new IllegalStateException("This resource is inactive.");
        if (quantity <= 0) throw new IllegalArgumentException("Allocation quantity must be greater than zero.");
        if (availableQuantity < quantity) throw new IllegalStateException("Only " + availableQuantity + " unit(s) are available.");
        availableQuantity -= quantity;
        updatedAt = Instant.now();
    }

    public void release(int quantity) {
        if (quantity <= 0) throw new IllegalArgumentException("Release quantity must be greater than zero.");
        if (availableQuantity + quantity > totalQuantity) throw new IllegalStateException("Release would exceed total resource quantity.");
        availableQuantity += quantity;
        updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public ResourceCategory getCategory() { return category; }
    public String getDescription() { return description; }
    public String getDeploymentZone() { return deploymentZone; }
    public int getTotalQuantity() { return totalQuantity; }
    public int getAvailableQuantity() { return availableQuantity; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
