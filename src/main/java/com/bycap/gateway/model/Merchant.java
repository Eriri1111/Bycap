package com.bycap.gateway.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Entidad JPA: Comercio (Merchant).
 *
 * Representa una empresa o negocio que utiliza la plataforma Bycap
 * para gestionar sus establecimientos y procesar pagos.
 *
 * Un comercio puede tener múltiples establecimientos (BusinessLocation)
 * y múltiples empleados (Employee).
 */
@Entity
@Table(name = "merchants")
public class Merchant {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "legal_name", nullable = false, length = 200)
    private String legalName;

    @Column(name = "commercial_name", nullable = false, length = 200)
    private String commercialName;

    /** NIT colombiano — único en la plataforma */
    @Column(name = "tax_id", nullable = false, unique = true, length = 20)
    private String taxId;

    @Column(name = "email", nullable = false, length = 150)
    private String email;

    @Column(name = "phone", length = 30)
    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private MerchantStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "merchant", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    private List<BusinessLocation> locations = new ArrayList<>();

    protected Merchant() {
        // Required by JPA
    }

    public Merchant(UUID id, String legalName, String commercialName,
                    String taxId, String email, String phone) {
        if (legalName == null || legalName.isBlank()) {
            throw new IllegalArgumentException("El nombre legal del comercio no puede estar vacío.");
        }
        if (commercialName == null || commercialName.isBlank()) {
            throw new IllegalArgumentException("El nombre comercial no puede estar vacío.");
        }
        if (taxId == null || taxId.isBlank()) {
            throw new IllegalArgumentException("El NIT/identificación tributaria no puede estar vacío.");
        }
        if (email == null || !email.contains("@")) {
            throw new IllegalArgumentException("El correo electrónico del comercio no tiene un formato válido.");
        }

        this.id             = id != null ? id : UUID.randomUUID();
        this.legalName      = legalName.trim();
        this.commercialName = commercialName.trim();
        this.taxId          = taxId.trim();
        this.email          = email.toLowerCase().trim();
        this.phone          = phone != null ? phone.trim() : null;
        this.status         = MerchantStatus.ACTIVE;
        this.createdAt      = LocalDateTime.now();
        this.updatedAt      = LocalDateTime.now();
    }

    // ── Estado ────────────────────────────────────────────────────────────────

    public void activate() {
        this.status    = MerchantStatus.ACTIVE;
        this.updatedAt = LocalDateTime.now();
    }

    public void deactivate() {
        this.status    = MerchantStatus.INACTIVE;
        this.updatedAt = LocalDateTime.now();
    }

    public void suspend() {
        this.status    = MerchantStatus.SUSPENDED;
        this.updatedAt = LocalDateTime.now();
    }

    public boolean isOperational() {
        return this.status == MerchantStatus.ACTIVE;
    }

    // ── Actualización de datos ─────────────────────────────────────────────────

    public void updateInfo(String legalName, String commercialName,
                           String email, String phone) {
        if (legalName != null && !legalName.isBlank()) {
            this.legalName = legalName.trim();
        }
        if (commercialName != null && !commercialName.isBlank()) {
            this.commercialName = commercialName.trim();
        }
        if (email != null && email.contains("@")) {
            this.email = email.toLowerCase().trim();
        }
        if (phone != null) {
            this.phone = phone.trim();
        }
        this.updatedAt = LocalDateTime.now();
    }

    // ── Getters ───────────────────────────────────────────────────────────────

    public UUID getId()                     { return id; }
    public String getLegalName()            { return legalName; }
    public String getCommercialName()       { return commercialName; }
    public String getTaxId()                { return taxId; }
    public String getEmail()                { return email; }
    public String getPhone()                { return phone; }
    public MerchantStatus getStatus()       { return status; }
    public LocalDateTime getCreatedAt()     { return createdAt; }
    public LocalDateTime getUpdatedAt()     { return updatedAt; }
    public List<BusinessLocation> getLocations() { return locations; }

    @Override
    public String toString() {
        return String.format("Merchant{id=%s, commercialName='%s', taxId='%s', status=%s}",
                id, commercialName, taxId, status);
    }
}
