package com.bycap.gateway.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entidad JPA: Asignación de Empleado a Establecimiento (EmployeeLocation).
 *
 * Modela la relación N:M entre Employee y BusinessLocation.
 * Un empleado puede estar asignado a varios establecimientos del MISMO comercio.
 *
 * Reglas de negocio encapsuladas:
 *  - Empleado y establecimiento deben pertenecer al mismo comercio.
 *  - No puede existir una asignación activa duplicada (restricción UNIQUE en BD).
 *  - La desactivación es un soft-delete (active = false), preservando historial.
 */
@Entity
@Table(
    name = "employee_locations",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_employee_location",
        columnNames = {"employee_id", "business_location_id"}
    )
)
public class EmployeeLocation {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false, updatable = false)
    private Employee employee;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "business_location_id", nullable = false, updatable = false)
    private BusinessLocation businessLocation;

    @Column(name = "assigned_at", nullable = false, updatable = false)
    private LocalDateTime assignedAt;

    @Column(name = "active", nullable = false)
    private boolean active;

    protected EmployeeLocation() {
        // Required by JPA
    }

    /**
     * Crea una asignación entre un empleado y un establecimiento.
     *
     * @param employee         Empleado a asignar.
     * @param businessLocation Establecimiento al que se asigna.
     * @throws IllegalArgumentException si empleado y establecimiento son de distintos comercios.
     */
    public EmployeeLocation(Employee employee, BusinessLocation businessLocation) {
        if (employee == null) {
            throw new IllegalArgumentException("El empleado no puede ser nulo.");
        }
        if (businessLocation == null) {
            throw new IllegalArgumentException("El establecimiento no puede ser nulo.");
        }
        if (!employee.getMerchantId().equals(businessLocation.getMerchant().getId())) {
            throw new IllegalArgumentException(
                "El empleado y el establecimiento no pertenecen al mismo comercio. " +
                "Empleado.merchantId=" + employee.getMerchantId() +
                ", Location.merchantId=" + businessLocation.getMerchant().getId());
        }

        this.id               = UUID.randomUUID();
        this.employee         = employee;
        this.businessLocation = businessLocation;
        this.assignedAt       = LocalDateTime.now();
        this.active           = true;
    }

    // ── Operaciones ───────────────────────────────────────────────────────────

    /** Desactiva la asignación (soft delete). No elimina el registro histórico. */
    public void deactivate() {
        this.active = false;
    }

    /** Reactiva una asignación previamente desactivada. */
    public void reactivate() {
        this.active = true;
    }

    // ── Getters ───────────────────────────────────────────────────────────────

    public UUID getId()                           { return id; }
    public Employee getEmployee()                 { return employee; }
    public BusinessLocation getBusinessLocation() { return businessLocation; }
    public LocalDateTime getAssignedAt()          { return assignedAt; }
    public boolean isActive()                     { return active; }

    @Override
    public String toString() {
        return String.format("EmployeeLocation{employee=%s, location=%s, active=%b}",
                employee.getId(), businessLocation.getId(), active);
    }
}
