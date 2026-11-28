package com.aegis.response.service;

import com.aegis.common.error.ApiException;
import com.aegis.response.api.ResponseRequests;
import com.aegis.response.api.ResponseView;
import com.aegis.response.client.ServiceContracts;
import com.aegis.response.domain.ResponseRecord;
import com.aegis.response.domain.ResponseRepository;
import com.aegis.response.domain.ResponseStatus;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.List;

@Service
public class ResponseWorkflowService {
    private final ResponseRepository responses;
    private final RestTemplate clients;

    public ResponseWorkflowService(ResponseRepository responses, RestTemplate clients) {
        this.responses = responses;
        this.clients = clients;
    }

    @Transactional
    public ResponseView dispatch(ResponseRequests.Dispatch dispatch) {
        ServiceContracts.IncidentSnapshot incident = requireIncident(dispatch.incidentId());
        if ("RESOLVED".equals(incident.status()) || "CLOSED".equals(incident.status())) {
            throw ApiException.conflict("A resolved or closed incident cannot be dispatched.");
        }

        java.util.UUID allocationReference = allocateResource(dispatch.resourceId(), dispatch.quantity());
        ResponseRecord saved;
        try {
            saved = responses.save(new ResponseRecord(dispatch.incidentId(), dispatch.resourceId(),
                    dispatch.quantity(), allocationReference, dispatch.responderName().trim()));
            updateIncident(dispatch.incidentId(), "IN_PROGRESS");
        } catch (RuntimeException failure) {
            releaseResource(dispatch.resourceId(), allocationReference);
            throw failure;
        }
        return ResponseView.from(saved);
    }

    @Transactional(readOnly = true)
    public List<ResponseView> list(Long incidentId) {
        List<ResponseRecord> result = incidentId == null ? responses.findAllByOrderByCreatedAtDesc()
                : responses.findByIncidentIdOrderByCreatedAtDesc(incidentId);
        return result.stream().map(ResponseView::from).toList();
    }

    @Transactional(readOnly = true)
    public ResponseView get(long id) { return ResponseView.from(find(id)); }

    @Transactional
    public ResponseView changeStatus(long id, ResponseStatus next) {
        ResponseRecord response = find(id);
        try {
            response.transitionTo(next);
        } catch (IllegalArgumentException exception) {
            throw ApiException.badRequest(exception.getMessage());
        }

        if (next == ResponseStatus.COMPLETED || next == ResponseStatus.CANCELLED) {
            String incidentStatus = next == ResponseStatus.COMPLETED ? "RESOLVED" : "CONFIRMED";
            updateIncident(response.getIncidentId(), incidentStatus);
            releaseResource(response.getResourceId(), response.getAllocationReference());
        }
        return ResponseView.from(response);
    }

    @Transactional
    public void delete(long id) {
        ResponseRecord response = find(id);
        if (!response.isTerminal()) {
            throw ApiException.conflict("Cancel or complete a response before deleting its record.");
        }
        responses.delete(response);
    }

    private ResponseRecord find(long id) {
        return responses.findById(id).orElseThrow(() -> ApiException.notFound("Response " + id + " was not found."));
    }

    private ServiceContracts.IncidentSnapshot requireIncident(long incidentId) {
        try {
            ServiceContracts.IncidentSnapshot incident = clients.getForObject(
                    "http://incident-service/api/incidents/{id}", ServiceContracts.IncidentSnapshot.class, incidentId);
            if (incident == null) throw new ApiException(HttpStatus.BAD_GATEWAY, "Incident service returned an empty response.");
            return incident;
        } catch (RestClientException exception) {
            throw downstreamFailure("Could not verify the incident with Incident Service.", exception);
        }
    }

    private java.util.UUID allocateResource(long resourceId, int quantity) {
        try {
            ServiceContracts.ResourceAllocationResult result = clients.postForObject("http://resource-service/api/resources/{id}/allocate",
                    new ServiceContracts.ResourceAllocationRequest(quantity), ServiceContracts.ResourceAllocationResult.class, resourceId);
            if (result == null || result.allocationReference() == null) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Resource service returned no allocation reference.");
            }
            return result.allocationReference();
        } catch (RestClientException exception) {
            throw downstreamFailure("Could not allocate the requested resource.", exception);
        }
    }

    private void releaseResource(long resourceId, java.util.UUID allocationReference) {
        try {
            clients.postForObject("http://resource-service/api/resources/{id}/release",
                    new ServiceContracts.ResourceReleaseRequest(allocationReference), Object.class, resourceId);
        } catch (RestClientException exception) {
            throw downstreamFailure("Could not release the resource allocation.", exception);
        }
    }

    private void updateIncident(long incidentId, String status) {
        try {
            clients.postForObject("http://incident-service/api/incidents/{id}/status",
                    new ServiceContracts.IncidentStatusUpdate(status), Object.class, incidentId);
        } catch (RestClientException exception) {
            throw downstreamFailure("Could not update the incident workflow.", exception);
        }
    }

    private ApiException downstreamFailure(String message, RestClientException exception) {
        if (exception instanceof HttpStatusCodeException httpException && httpException.getStatusCode().is4xxClientError()) {
            HttpStatus downstreamStatus = HttpStatus.resolve(httpException.getStatusCode().value());
            if (downstreamStatus != null) return new ApiException(downstreamStatus, message + " " + downstreamStatus.getReasonPhrase() + ".");
        }
        return new ApiException(HttpStatus.BAD_GATEWAY, message + " A downstream service is unavailable.");
    }
}
