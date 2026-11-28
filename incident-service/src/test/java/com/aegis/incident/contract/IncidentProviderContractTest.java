package com.aegis.incident.contract;

import com.aegis.incident.api.IncidentController;
import com.aegis.incident.api.IncidentRequests;
import com.aegis.incident.api.IncidentView;
import com.aegis.incident.domain.IncidentSeverity;
import com.aegis.incident.domain.IncidentStatus;
import com.aegis.incident.service.IncidentService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.dataformat.yaml.YAMLMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.io.IOException;
import java.io.InputStream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class IncidentProviderContractTest {
    private static final Instant CONTRACT_TIME = Instant.parse("2026-11-29T00:00:00Z");
    private static final IncidentView CONTRACT_INCIDENT = new IncidentView(42L, "Riverside flood",
            "Rising water near homes", "FLOOD", "North Bridge", IncidentSeverity.HIGH,
            IncidentStatus.REPORTED, "Control Room", CONTRACT_TIME, CONTRACT_TIME);

    private IncidentService service;
    private MockMvc mvc;
    private final ObjectMapper json = new ObjectMapper().findAndRegisterModules()
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    private final YAMLMapper yaml = new YAMLMapper();

    @BeforeEach
    void setUp() {
        service = mock(IncidentService.class);
        mvc = standaloneSetup(new IncidentController(service))
                .setMessageConverters(new MappingJackson2HttpMessageConverter(json)).build();
    }

    @Test
    void createIncidentMatchesThePublishedProviderContract() throws Exception {
        when(service.create(any(IncidentRequests.IncidentForm.class))).thenReturn(CONTRACT_INCIDENT);
        assertContract("create-incident.yml");
        verify(service).create(new IncidentRequests.IncidentForm("Riverside flood", "Rising water near homes",
                "FLOOD", "North Bridge", IncidentSeverity.HIGH, "Control Room"));
    }

    @Test
    void getIncidentMatchesThePublishedProviderContract() throws Exception {
        when(service.get(42L)).thenReturn(CONTRACT_INCIDENT);
        assertContract("get-incident-by-id.yml");
    }

    private void assertContract(String contractFile) throws Exception {
        JsonNode contract = readContract(contractFile);
        JsonNode requestSpec = contract.path("request");
        MockHttpServletRequestBuilder call = request(
                HttpMethod.valueOf(requestSpec.path("method").asText()), requestSpec.path("url").asText());
        requestSpec.path("headers").fields().forEachRemaining(header ->
                call.header(header.getKey(), header.getValue().asText()));
        if (requestSpec.has("body")) {
            call.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(requestSpec.path("body")));
        }

        var result = mvc.perform(call).andReturn();
        assertEquals(contract.path("response").path("status").asInt(), result.getResponse().getStatus());
        assertEquals(contract.path("response").path("body"), json.readTree(result.getResponse().getContentAsString()));
    }

    private JsonNode readContract(String file) throws IOException {
        try (InputStream source = getClass().getResourceAsStream("/contracts/incidents/" + file)) {
            if (source == null) throw new IOException("Missing incident contract fixture: " + file);
            return yaml.readTree(source);
        }
    }
}
