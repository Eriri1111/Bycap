package com.bycap.gateway.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entidad JPA: Establecimiento (BusinessLocation).
 *
 * Representa una sucursal, tienda o punto físico perteneciente a un
 * comercio (Merchant). Un comercio puede tener múltiples establecimientos.
 *
 * Reglas de negocio encapsuladas:
 *  - El código del establecimiento es único dentro del mismo comercio.
 *  - Solo establecimientos ACTIVE pueden recibir pagos.
 *  - Un establecimiento CLOSED no puede volver a ACTIVE directamente.
 */
@Entity
@Table(
    name = "business_locations",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_location_merchant_code",
        columnNames = {"merchant_id", "code"}
    )
)
public class BusinessLocation {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "merchant_id", nullable = false, updatable = false)
    private Merchant merchant;

    @Column(name = "name", nullable = false, length = 200)
    private String name;

    /** Código interno único por comercio (ej. "VDU-001") */
    @Column(name = "code", nullable = false, length = 50)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(name = "business_type", nullable = false, length = 30)
    private BusinessType businessType;

    @Column(name = "address", length = 300)
    private String address;

    @Column(name = "city", length = 100)
    private String city;

    @Column(name = "department", length = 100)
    private String department;

    @Column(name = "country", nullable = false, length = 50)
    private String country;

    @Column(name = "phone", length = 30)
    private String phone;

    @Column(name = "email", length = 150)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private LocationStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected BusinessLocation() {
        // Required by JPA
    }

    public BusinessLocation(UUID id, Merchant merchant, String name, String code,
                             BusinessType businessType, String address, String city,
                             String department, String country, String phone, String email) {
        if (merchant == null) {
            throw new IllegalArgumentException("El comercio no puede ser nulo.");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("El nombre del establecimiento no puede estar vacío.");
        }
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("El código del establecimiento no puede estar vacío.");
        }

        this.id           = id != null ? id : UUID.randomUUID();
        this.merchant     = merchant;
        this.name         = name.trim();
        this.code         = code.trim().toUpperCase();
        this.businessType = businessType != null ? businessType : BusinessType.STORE;
        this.address      = address;
        this.city         = city;
        this.department   = department;
        this.country      = (country != null && !country.isBlank()) ? country.trim() : "Colombia";
        this.phone        = phone;
        this.email        = email != null ? email.toLowerCase().trim() : null;
        this.status       = LocationStatus.ACTIVE;
        this.createdAt    = LocalDateTime.now();
        this.updatedAt    = LocalDateTime.now();
    }

    // ── Estado ────────────────────────────────────────────────────────────────

    public void activate() {
        if (this.status == LocationStatus.CLOSED) {
            throw new IllegalStateException(
                "Un establecimiento CERRADO no puede activarse directamente. Cree uno nuevo.");
        }
        this.status    = LocationStatus.ACTIVE;
        this.updatedAt = LocalDateTime.now();
    }

    public void deactivate() {
        this.status    = LocationStatus.INACTIVE;
        this.updatedAt = LocalDateTime.now();
    }

    public void close() {
        this.status    = LocationStatus.CLOSED;
        this.updatedAt = LocalDateTime.now();
    }

    public boolean isOperational() {
        return this.status == LocationStatus.ACTIVE;
    }

    // ── Actualización ─────────────────────────────────────────────────────────

    public void updateInfo(String name, BusinessType businessType, String address,
                           String city, String department, String country,
                           String phone, String email) {
        if (name != null && !name.isBlank())       this.name         = name.trim();
        if (businessType != null)                   this.businessType = businessType;
        if (address != null)                        this.address      = address.trim();
        if (city != null && !city.isBlank())        this.city         = city.trim();
        if (department != null)                     this.department   = department.trim();
        if (country != null && !country.isBlank())  this.country      = country.trim();
        if (phone != null)                          this.phone        = phone.trim();
        if (email != null && email.contains("@"))   this.email        = email.toLowerCase().trim();
        this.updatedAt = LocalDateTime.now();
    }

    // ── Getters ───────────────────────────────────────────────────────────────

    public UUID getId()                 { return id; }
    public Merchant getMerchant()       { return merchant; }
    public String getName()             { return name; }
    public String getCode()             { return code; }
    public BusinessType getBusinessType() { return businessType; }
    public String getAddress()          { return address; }
    public String getCity()             { return city; }
    public String getDepartment()       { return department; }
    public String getCountry()          { return country; }
    public String getPhone()            { return phone; }
    public String getEmail()            { return email; }
    public LocationStatus getStatus()   { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    @Override
    public String toString() {
        return String.format("BusinessLocation{id=%s, name='%s', code='%s', merchant=%s, status=%s}",
                id, name, code, merchant.getId(), status);
    }
}
