package com.aegis.resource.api;

import com.aegis.resource.service.ResourceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/resources")
public class ResourceController {
    private final ResourceService resources;

    public ResourceController(ResourceService resources) {
        this.resources = resources;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('OFFICIAL')")
    public ResourceView create(@Valid @RequestBody ResourceRequests.ResourceForm form) {
        return resources.create(form);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OFFICIAL','RESPONDER')")
    public List<ResourceView> list() { return resources.list(); }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('OFFICIAL','RESPONDER')")
    public ResourceView get(@PathVariable long id) { return resources.get(id); }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('OFFICIAL')")
    public ResourceView update(@PathVariable long id, @Valid @RequestBody ResourceRequests.ResourceForm form) {
        return resources.update(id, form);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('OFFICIAL')")
    public void delete(@PathVariable long id) { resources.delete(id); }

    @PostMapping("/{id}/allocate")
    @PreAuthorize("hasAnyRole('OFFICIAL','RESPONDER')")
    public AllocationView allocate(@PathVariable long id, @Valid @RequestBody ResourceRequests.Quantity quantity) {
        return resources.allocate(id, quantity.quantity());
    }

    @PostMapping("/{id}/release")
    @PreAuthorize("hasAnyRole('OFFICIAL','RESPONDER')")
    public ResourceView release(@PathVariable long id, @Valid @RequestBody ResourceRequests.Release release) {
        return resources.release(id, release.allocationReference());
    }
}
