package com.aegis.resource;

import com.aegis.resource.domain.RescueResource;
import com.aegis.resource.domain.ResourceCategory;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RescueResourceDomainTest {
    @Test
    void allocationAndReleaseKeepAvailableQuantityWithinTheTotal() {
        RescueResource resource = new RescueResource("North boat", ResourceCategory.RESCUE_BOAT,
                "Boat and crew", "North", 3);

        resource.allocate(2);
        assertEquals(1, resource.getAvailableQuantity());
        assertThrows(IllegalStateException.class, () -> resource.allocate(2));

        resource.release(2);
        assertEquals(3, resource.getAvailableQuantity());
        assertThrows(IllegalStateException.class, () -> resource.release(1));
    }

    @Test
    void quantityUpdateCannotReduceInventoryBelowAlreadyAllocatedUnits() {
        RescueResource resource = new RescueResource("North boat", ResourceCategory.RESCUE_BOAT,
                "Boat and crew", "North", 3);
        resource.allocate(2);

        assertThrows(IllegalArgumentException.class, () -> resource.update("North boat",
                ResourceCategory.RESCUE_BOAT, "Boat and crew", "North", 1));

        resource.update("North boat", ResourceCategory.RESCUE_BOAT, "Boat and crew", "North", 4);
        assertEquals(2, resource.getAvailableQuantity());
        assertEquals(4, resource.getTotalQuantity());
    }
}
