package com.aegis.incident;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class IncidentApiIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper objectMapper;

    @Test
    @WithMockUser(roles = "OFFICIAL")
    void incidentCrudLifecycle() throws Exception {
        String createBody = """
                {"title":"Bridge flooding","description":"Water rising near the north bridge","category":"FLOOD","location":"North Bridge","severity":"HIGH","reporterName":"Control Room"}
                """;

        var created = mvc.perform(post("/api/incidents").contentType(MediaType.APPLICATION_JSON).content(createBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.status").value("REPORTED"))
                .andReturn();
        JsonNode createdIncident = objectMapper.readTree(created.getResponse().getContentAsString());
        long id = createdIncident.path("id").asLong();
        assertNotNull(createdIncident.get("id"));

        String updateBody = """
                {"title":"Bridge flooding verified","description":"Water is over the north bank","category":"FLOOD","location":"North Bridge","severity":"CRITICAL","reporterName":"Field Team"}
                """;
        mvc.perform(put("/api/incidents/{id}", id).contentType(MediaType.APPLICATION_JSON).content(updateBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Bridge flooding verified"))
                .andExpect(jsonPath("$.severity").value("CRITICAL"));

        mvc.perform(get("/api/incidents/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reporterName").value("Field Team"));
        mvc.perform(get("/api/incidents"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Bridge flooding verified"));

        mvc.perform(delete("/api/incidents/{id}", id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/incidents/{id}", id)).andExpect(status().isNotFound());
    }
}
