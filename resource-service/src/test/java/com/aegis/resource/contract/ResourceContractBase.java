package com.aegis.resource.contract;

import com.aegis.resource.api.ResourceController;
import com.aegis.resource.api.ResourceRequests;
import com.aegis.resource.api.ResourceView;
import com.aegis.resource.domain.ResourceCategory;
import com.aegis.resource.service.ResourceService;
import io.restassured.module.mockmvc.RestAssuredMockMvc;
import org.junit.jupiter.api.BeforeEach;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public abstract class ResourceContractBase {
    private static final Instant CONTRACT_TIME = Instant.parse("2026-11-29T00:00:00Z");
    private static final ResourceView CONTRACT_RESOURCE = new ResourceView(21L, "North rescue boat",
            ResourceCategory.RESCUE_BOAT, "Boat and trained crew", "North", 3, 3, true,
            CONTRACT_TIME, CONTRACT_TIME);

    @BeforeEach
    protected void setUpResourceContractEndpoint() {
        ResourceService service = mock(ResourceService.class);
        when(service.get(21L)).thenReturn(CONTRACT_RESOURCE);
        when(service.create(any(ResourceRequests.ResourceForm.class))).thenReturn(CONTRACT_RESOURCE);
        RestAssuredMockMvc.standaloneSetup(new ResourceController(service));
    }
}
