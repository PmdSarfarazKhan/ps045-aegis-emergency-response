package com.aegis.incident.api;

import com.aegis.incident.domain.IncidentStatus;
import com.aegis.incident.service.IncidentService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/incidents")
public class IncidentController {
    private final IncidentService incidents;

    public IncidentController(IncidentService incidents) {
        this.incidents = incidents;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('OFFICIAL','RESPONDER')")
    public IncidentView create(@Valid @RequestBody IncidentRequests.IncidentForm form) {
        return incidents.create(form);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OFFICIAL','RESPONDER')")
    public List<IncidentView> list(@RequestParam(required = false) IncidentStatus status) {
        return incidents.list(status);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('OFFICIAL','RESPONDER')")
    public IncidentView get(@PathVariable long id) {
        return incidents.get(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('OFFICIAL')")
    public IncidentView update(@PathVariable long id, @Valid @RequestBody IncidentRequests.IncidentForm form) {
        return incidents.update(id, form);
    }

    @org.springframework.web.bind.annotation.RequestMapping(path = "/{id}/status", method = {RequestMethod.PATCH, RequestMethod.POST})
    @PreAuthorize("hasAnyRole('OFFICIAL','RESPONDER')")
    public IncidentView changeStatus(@PathVariable long id, @Valid @RequestBody IncidentRequests.StatusUpdate status) {
        return incidents.changeStatus(id, status.status());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('OFFICIAL')")
    public void delete(@PathVariable long id) {
        incidents.delete(id);
    }
}
