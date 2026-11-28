package com.aegis.resource.api;

import com.aegis.resource.domain.RescueResource;
import com.aegis.resource.domain.ResourceCategory;

import java.time.Instant;

public record ResourceView(Long id, String name, ResourceCategory category, String description,
                           String deploymentZone, int totalQuantity, int availableQuantity,
                           boolean active, Instant createdAt, Instant updatedAt) {
    public static ResourceView from(RescueResource resource) {
        return new ResourceView(resource.getId(), resource.getName(), resource.getCategory(), resource.getDescription(),
                resource.getDeploymentZone(), resource.getTotalQuantity(), resource.getAvailableQuantity(),
                resource.isActive(), resource.getCreatedAt(), resource.getUpdatedAt());
    }
}
