package com.aegis.resource.api;

import java.util.UUID;

public record AllocationView(Long resourceId, UUID allocationReference, int allocatedQuantity, int remainingAvailable) { }
