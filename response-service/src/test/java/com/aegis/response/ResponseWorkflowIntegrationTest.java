package com.aegis.response;

import com.aegis.response.client.ServiceContracts;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestTemplate;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ResponseWorkflowIntegrationTest {
    @Autowired MockMvc mvc;
    @MockBean RestTemplate clients;

    @Test
    @WithMockUser(roles = "RESPONDER")
    void dispatchVerifiesIncidentReservesResourceAndUpdatesIncident() throws Exception {
        UUID allocationReference = UUID.randomUUID();
        when(clients.getForObject(eq("http://incident-service/api/incidents/{id}"),
                eq(ServiceContracts.IncidentSnapshot.class), eq(1L)))
                .thenReturn(new ServiceContracts.IncidentSnapshot(1L, "REPORTED"));
        when(clients.postForObject(eq("http://resource-service/api/resources/{id}/allocate"), any(),
                eq(ServiceContracts.ResourceAllocationResult.class), eq(2L)))
                .thenReturn(new ServiceContracts.ResourceAllocationResult(2L, allocationReference, 1, 3));

        String body = """
                {"incidentId":1,"resourceId":2,"quantity":1,"responderName":"North Team 1"}
                """;
        mvc.perform(post("/api/responses").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DISPATCHED"))
                .andExpect(jsonPath("$.incidentId").value(1));

        verify(clients).postForObject(eq("http://incident-service/api/incidents/{id}/status"), any(),
                eq(Object.class), eq(1L));
    }
}
