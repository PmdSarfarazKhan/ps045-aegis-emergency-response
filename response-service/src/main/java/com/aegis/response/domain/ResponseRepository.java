package com.aegis.response.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ResponseRepository extends JpaRepository<ResponseRecord, Long> {
    List<ResponseRecord> findAllByOrderByCreatedAtDesc();
    List<ResponseRecord> findByIncidentIdOrderByCreatedAtDesc(Long incidentId);
}
