package com.aegis.gateway.api;

import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/system")
public class SystemStatusController {
    private static final List<String> EXPECTED_SERVICES = List.of(
            "discovery-server", "auth-service", "incident-service", "resource-service",
            "response-service", "api-gateway");

    private final DiscoveryClient discoveryClient;

    public SystemStatusController(DiscoveryClient discoveryClient) {
        this.discoveryClient = discoveryClient;
    }

    @GetMapping("/services")
    public List<ServiceSummary> services() {
        return EXPECTED_SERVICES.stream().map(serviceId -> {
            List<InstanceSummary> instances = discoveryClient.getInstances(serviceId).stream()
                    .map(SystemStatusController::toSummary)
                    .toList();
            return new ServiceSummary(serviceId, instances.size(), instances.isEmpty() ? "DOWN" : "UP", instances);
        }).toList();
    }

    private static InstanceSummary toSummary(ServiceInstance instance) {
        return new InstanceSummary(instance.getHost(), instance.getPort(), instance.isSecure());
    }

    public record ServiceSummary(String serviceId, int instanceCount, String status,
                                 List<InstanceSummary> instances) { }

    public record InstanceSummary(String host, int port, boolean secure) { }
}
