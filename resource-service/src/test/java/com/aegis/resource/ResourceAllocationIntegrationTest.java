package com.aegis.resource;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.junit.jupiter.api.Assertions.assertEquals;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ResourceAllocationIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper objectMapper;

    @Test
    @WithMockUser(roles = "OFFICIAL")
    void allocateDecrementsAvailableQuantity() throws Exception {
        String form = """
                {"name":"North boat team","category":"RESCUE_BOAT","description":"Inflatable boats","deploymentZone":"North","totalQuantity":4}
                """;
        MvcResult created = mvc.perform(post("/api/resources").contentType(MediaType.APPLICATION_JSON).content(form))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.id").isNumber()).andReturn();
        long id = objectMapper.readTree(created.getResponse().getContentAsString()).path("id").asLong();

        MvcResult allocation = mvc.perform(post("/api/resources/{id}/allocate", id)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"quantity\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.allocatedQuantity").value(2))
                .andExpect(jsonPath("$.remainingAvailable").value(2))
                .andReturn();
        JsonNode allocationBody = objectMapper.readTree(allocation.getResponse().getContentAsString());
        String reference = allocationBody.get("allocationReference").asText();

        mvc.perform(post("/api/resources/{id}/release", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"allocationReference\":\"" + reference + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableQuantity").value(4));
        mvc.perform(post("/api/resources/{id}/release", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"allocationReference\":\"" + reference + "\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(roles = "OFFICIAL")
    void resourceCrudLifecycle() throws Exception {
        String form = """
                {"name":"East rescue van","category":"AMBULANCE","description":"Mobile medical unit","deploymentZone":"East","totalQuantity":2}
                """;
        MvcResult created = mvc.perform(post("/api/resources").contentType(MediaType.APPLICATION_JSON).content(form))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andReturn();
        long id = objectMapper.readTree(created.getResponse().getContentAsString()).path("id").asLong();

        String update = """
                {"name":"East rescue van updated","category":"AMBULANCE","description":"Mobile medical unit with radio","deploymentZone":"East","totalQuantity":3}
                """;
        mvc.perform(put("/api/resources/{id}", id).contentType(MediaType.APPLICATION_JSON).content(update))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("East rescue van updated"))
                .andExpect(jsonPath("$.totalQuantity").value(3))
                .andExpect(jsonPath("$.availableQuantity").value(3));

        mvc.perform(get("/api/resources/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deploymentZone").value("East"));
        mvc.perform(get("/api/resources"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        mvc.perform(delete("/api/resources/{id}", id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/resources/{id}", id)).andExpect(status().isNotFound());
    }
}
