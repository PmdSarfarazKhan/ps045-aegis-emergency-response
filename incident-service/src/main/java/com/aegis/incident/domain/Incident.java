package com.aegis.incident.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;

@Entity
@Table(name = "incidents")
public class Incident {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 120)
    private String title;
    @Column(nullable = false, length = 2000)
    private String description;
    @Column(nullable = false, length = 60)
    private String category;
    @Column(nullable = false, length = 180)
    private String location;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 16)
    private IncidentSeverity severity;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private IncidentStatus status = IncidentStatus.REPORTED;
    @Column(nullable = false, length = 80)
    private String reporterName;
    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
    @Column(nullable = false)
    private Instant updatedAt = Instant.now();
    @Version
    private Long version;

    protected Incident() { }

    public Incident(String title, String description, String category, String location,
                    IncidentSeverity severity, String reporterName) {
        this.title = title;
        this.description = description;
        this.category = category;
        this.location = location;
        this.severity = severity;
        this.reporterName = reporterName;
    }

    public void update(String title, String description, String category, String location,
                       IncidentSeverity severity, String reporterName) {
        this.title = title;
        this.description = description;
        this.category = category;
        this.location = location;
        this.severity = severity;
        this.reporterName = reporterName;
        this.updatedAt = Instant.now();
    }

    public void changeStatus(IncidentStatus status) {
        this.status = status;
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getCategory() { return category; }
    public String getLocation() { return location; }
    public IncidentSeverity getSeverity() { return severity; }
    public IncidentStatus getStatus() { return status; }
    public String getReporterName() { return reporterName; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
