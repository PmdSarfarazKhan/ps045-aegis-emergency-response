package com.aegis.response.api;

import com.aegis.response.domain.ResponseStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class ResponseRequests {
    private ResponseRequests() { }

    public record Dispatch(@NotNull @Min(1) Long incidentId,
                           @NotNull @Min(1) Long resourceId,
                           @Min(1) int quantity,
                           @NotBlank @Size(max = 80) String responderName) { }

    public record StatusChange(@NotNull ResponseStatus status) { }
}
