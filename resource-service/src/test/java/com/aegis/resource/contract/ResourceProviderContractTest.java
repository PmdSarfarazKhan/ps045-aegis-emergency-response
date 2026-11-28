package com.aegis.resource.contract;

import com.aegis.resource.api.ResourceController;
import com.aegis.resource.api.ResourceRequests;
import com.aegis.resource.api.ResourceView;
import com.aegis.resource.domain.ResourceCategory;
import com.aegis.resource.service.ResourceService;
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

class ResourceProviderContractTest {
    private static final Instant CONTRACT_TIME = Instant.parse("2026-11-29T00:00:00Z");
    private static final ResourceView CONTRACT_RESOURCE = new ResourceView(21L, "North rescue boat",
            ResourceCategory.RESCUE_BOAT, "Boat and trained crew", "North", 3, 3, true,
            CONTRACT_TIME, CONTRACT_TIME);

    private ResourceService service;
    private MockMvc mvc;
    private final ObjectMapper json = new ObjectMapper().findAndRegisterModules()
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    private final YAMLMapper yaml = new YAMLMapper();

    @BeforeEach
    void setUp() {
        service = mock(ResourceService.class);
        mvc = standaloneSetup(new ResourceController(service))
                .setMessageConverters(new MappingJackson2HttpMessageConverter(json)).build();
    }

    @Test
    void createResourceMatchesThePublishedProviderContract() throws Exception {
        when(service.create(any(ResourceRequests.ResourceForm.class))).thenReturn(CONTRACT_RESOURCE);
        assertContract("create-resource.yml");
        verify(service).create(new ResourceRequests.ResourceForm("North rescue boat", ResourceCategory.RESCUE_BOAT,
                "Boat and trained crew", "North", 3));
    }

    @Test
    void getResourceMatchesThePublishedProviderContract() throws Exception {
        when(service.get(21L)).thenReturn(CONTRACT_RESOURCE);
        assertContract("get-resource-by-id.yml");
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
        try (InputStream source = getClass().getResourceAsStream("/contracts/resources/" + file)) {
            if (source == null) throw new IOException("Missing resource contract fixture: " + file);
            return yaml.readTree(source);
        }
    }
}
