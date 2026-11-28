package com.aegis.response;

import com.aegis.response.domain.ResponseRecord;
import com.aegis.response.domain.ResponseStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import java.util.UUID;

class ResponseStatusTest {
    @Test
    void followsDispatchWorkflowAndRejectsSkippingSteps() {
        ResponseRecord response = new ResponseRecord(1L, 2L, 1, UUID.randomUUID(), "Field Team A");
        assertThrows(IllegalArgumentException.class, () -> response.transitionTo(ResponseStatus.ON_SCENE));
        response.transitionTo(ResponseStatus.EN_ROUTE);
        response.transitionTo(ResponseStatus.ON_SCENE);
        response.transitionTo(ResponseStatus.COMPLETED);
        assertEquals(ResponseStatus.COMPLETED, response.getStatus());
        assertThrows(IllegalArgumentException.class, () -> response.transitionTo(ResponseStatus.CANCELLED));
    }
}
