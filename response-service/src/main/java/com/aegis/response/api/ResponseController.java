package com.aegis.response.api;

import com.aegis.response.domain.ResponseStatus;
import com.aegis.response.service.ResponseWorkflowService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/responses")
public class ResponseController {
    private final ResponseWorkflowService responses;

    public ResponseController(ResponseWorkflowService responses) {
        this.responses = responses;
    }

    @PostMapping
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('OFFICIAL','RESPONDER')")
    public ResponseView dispatch(@Valid @RequestBody ResponseRequests.Dispatch dispatch) {
        return responses.dispatch(dispatch);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OFFICIAL','RESPONDER')")
    public List<ResponseView> list(@RequestParam(required = false) Long incidentId) {
        return responses.list(incidentId);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('OFFICIAL','RESPONDER')")
    public ResponseView get(@PathVariable long id) { return responses.get(id); }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('OFFICIAL','RESPONDER')")
    public ResponseView changeStatus(@PathVariable long id, @Valid @RequestBody ResponseRequests.StatusChange change) {
        return responses.changeStatus(id, change.status());
    }

    @DeleteMapping("/{id}")
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('OFFICIAL')")
    public void delete(@PathVariable long id) { responses.delete(id); }
}
