package com.aegis.resource.domain;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface ResourceAllocationRepository extends JpaRepository<ResourceAllocation, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from ResourceAllocation a where a.id = :id")
    Optional<ResourceAllocation> findByIdForUpdate(@Param("id") UUID id);
}
