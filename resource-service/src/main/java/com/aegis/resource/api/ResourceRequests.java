package com.aegis.resource.api;

import com.aegis.resource.domain.ResourceCategory;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public final class ResourceRequests {
    private ResourceRequests() { }

    public record ResourceForm(@NotBlank @Size(max = 120) String name,
                               @NotNull ResourceCategory category,
                               @Size(max = 1000) String description,
                               @NotBlank @Size(max = 120) String deploymentZone,
                               @Min(1) int totalQuantity) { }

    public record Quantity(@Min(1) int quantity) { }
    public record Release(@NotNull UUID allocationReference) { }
}
