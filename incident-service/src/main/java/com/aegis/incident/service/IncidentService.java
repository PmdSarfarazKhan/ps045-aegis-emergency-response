package com.aegis.incident.service;

import com.aegis.common.error.ApiException;
import com.aegis.incident.api.IncidentRequests;
import com.aegis.incident.api.IncidentView;
import com.aegis.incident.domain.Incident;
import com.aegis.incident.domain.IncidentRepository;
import com.aegis.incident.domain.IncidentStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class IncidentService {
    private final IncidentRepository incidents;

    public IncidentService(IncidentRepository incidents) {
        this.incidents = incidents;
    }

    @Transactional
    public IncidentView create(IncidentRequests.IncidentForm form) {
        Incident incident = new Incident(form.title().trim(), form.description().trim(), form.category().trim(),
                form.location().trim(), form.severity(), form.reporterName().trim());
        return IncidentView.from(incidents.save(incident));
    }

    @Transactional(readOnly = true)
    public List<IncidentView> list(IncidentStatus status) {
        return (status == null ? incidents.findAllByOrderByCreatedAtDesc() : incidents.findByStatusOrderByCreatedAtDesc(status))
                .stream().map(IncidentView::from).toList();
    }

    @Transactional(readOnly = true)
    public IncidentView get(long id) {
        return IncidentView.from(find(id));
    }

    @Transactional
    public IncidentView update(long id, IncidentRequests.IncidentForm form) {
        Incident incident = find(id);
        incident.update(form.title().trim(), form.description().trim(), form.category().trim(), form.location().trim(),
                form.severity(), form.reporterName().trim());
        return IncidentView.from(incident);
    }

    @Transactional
    public IncidentView changeStatus(long id, IncidentStatus status) {
        Incident incident = find(id);
        incident.changeStatus(status);
        return IncidentView.from(incident);
    }

    @Transactional
    public void delete(long id) {
        incidents.delete(find(id));
    }

    private Incident find(long id) {
        return incidents.findById(id).orElseThrow(() -> ApiException.notFound("Incident " + id + " was not found."));
    }
}
