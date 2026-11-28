package com.aegis.resource.domain;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ResourceRepository extends JpaRepository<RescueResource, Long> {
    List<RescueResource> findAllByOrderByDeploymentZoneAscNameAsc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from RescueResource r where r.id = :id")
    Optional<RescueResource> findByIdForUpdate(@Param("id") long id);
}
