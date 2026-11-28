package com.aegis.resource.service;

import com.aegis.common.error.ApiException;
import com.aegis.resource.api.AllocationView;
import com.aegis.resource.api.ResourceRequests;
import com.aegis.resource.api.ResourceView;
import com.aegis.resource.domain.RescueResource;
import com.aegis.resource.domain.ResourceAllocation;
import com.aegis.resource.domain.ResourceAllocationRepository;
import com.aegis.resource.domain.ResourceRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class ResourceService {
    private final ResourceRepository resources;
    private final ResourceAllocationRepository allocations;

    public ResourceService(ResourceRepository resources, ResourceAllocationRepository allocations) {
        this.resources = resources;
        this.allocations = allocations;
    }

    @Transactional
    public ResourceView create(ResourceRequests.ResourceForm form) {
        RescueResource resource = new RescueResource(form.name().trim(), form.category(), clean(form.description()),
                form.deploymentZone().trim(), form.totalQuantity());
        return ResourceView.from(resources.save(resource));
    }

    @Transactional(readOnly = true)
    public List<ResourceView> list() {
        return resources.findAllByOrderByDeploymentZoneAscNameAsc().stream().map(ResourceView::from).toList();
    }

    @Transactional(readOnly = true)
    public ResourceView get(long id) {
        return ResourceView.from(find(id));
    }

    @Transactional
    public ResourceView update(long id, ResourceRequests.ResourceForm form) {
        RescueResource resource = findForUpdate(id);
        try {
            resource.update(form.name().trim(), form.category(), clean(form.description()), form.deploymentZone().trim(), form.totalQuantity());
        } catch (IllegalArgumentException exception) {
            throw ApiException.conflict(exception.getMessage());
        }
        return ResourceView.from(resource);
    }

    @Transactional
    public void delete(long id) {
        RescueResource resource = findForUpdate(id);
        if (resource.getAvailableQuantity() != resource.getTotalQuantity()) {
            throw ApiException.conflict("A resource with allocated units cannot be deleted.");
        }
        resources.delete(resource);
    }

    @Transactional
    public AllocationView allocate(long id, int quantity) {
        RescueResource resource = findForUpdate(id);
        try {
            resource.allocate(quantity);
        } catch (IllegalArgumentException exception) {
            throw ApiException.badRequest(exception.getMessage());
        } catch (IllegalStateException exception) {
            throw new ApiException(HttpStatus.CONFLICT, exception.getMessage());
        }
        UUID allocationReference = UUID.randomUUID();
        allocations.save(new ResourceAllocation(allocationReference, id, quantity));
        return new AllocationView(id, allocationReference, quantity, resource.getAvailableQuantity());
    }

    @Transactional
    public ResourceView release(long id, UUID allocationReference) {
        ResourceAllocation allocation = allocations.findByIdForUpdate(allocationReference)
                .orElseThrow(() -> ApiException.notFound("Allocation reference was not found."));
        if (!allocation.getResourceId().equals(id)) {
            throw ApiException.badRequest("Allocation reference does not belong to this resource.");
        }
        if (!allocation.isActive()) {
            throw ApiException.conflict("This allocation has already been released.");
        }
        RescueResource resource = findForUpdate(id);
        try {
            resource.release(allocation.getQuantity());
            allocation.markReleased();
        } catch (IllegalArgumentException exception) {
            throw ApiException.badRequest(exception.getMessage());
        } catch (IllegalStateException exception) {
            throw ApiException.conflict(exception.getMessage());
        }
        return ResourceView.from(resource);
    }

    private RescueResource find(long id) {
        return resources.findById(id).orElseThrow(() -> ApiException.notFound("Resource " + id + " was not found."));
    }

    private RescueResource findForUpdate(long id) {
        return resources.findByIdForUpdate(id).orElseThrow(() -> ApiException.notFound("Resource " + id + " was not found."));
    }

    private String clean(String text) {
        return text == null ? "" : text.trim();
    }
}
