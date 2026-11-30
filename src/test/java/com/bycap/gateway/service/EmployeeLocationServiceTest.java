package com.bycap.gateway.service;

import com.bycap.gateway.dao.BusinessLocationRepository;
import com.bycap.gateway.dao.EmployeeLocationRepository;
import com.bycap.gateway.dao.EmployeeRepository;
import com.bycap.gateway.dto.EmployeeLocationResponseDTO;
import com.bycap.gateway.exception.BusinessLocationNotFoundException;
import com.bycap.gateway.exception.DuplicateEmployeeAssignmentException;
import com.bycap.gateway.exception.EmployeeAssignmentNotFoundException;
import com.bycap.gateway.exception.EmployeeNotFoundException;
import com.bycap.gateway.exception.InvalidEmployeeLocationAssignmentException;
import com.bycap.gateway.model.BusinessLocation;
import com.bycap.gateway.model.BusinessType;
import com.bycap.gateway.model.Employee;
import com.bycap.gateway.model.EmployeeLocation;
import com.bycap.gateway.model.Merchant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Pruebas unitarias de EmployeeLocationService (asignar empleados a locales).
 */
@ExtendWith(MockitoExtension.class)
class EmployeeLocationServiceTest {

    private static final UUID MERCHANT_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @Mock
    private EmployeeLocationRepository assignmentRepository;

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private BusinessLocationRepository locationRepository;

    private EmployeeLocationService service;
    private BusinessLocation location;
    private Employee cashier;

    @BeforeEach
    void setUp() {
        service = new EmployeeLocationService(assignmentRepository, employeeRepository, locationRepository);
        Merchant merchant = new Merchant(MERCHANT_ID, "Bycap S.A.S.", "Bycap", "900123456-1", "admin@bycap.io", null);
        location = new BusinessLocation(null, merchant, "Restaurante El Rancho", "RST-001",
                BusinessType.RESTAURANT, null, "Valledupar", null, null, null, null);
        cashier = new Employee(null, "Santiago Mendoza", "santiago@bycap.io", MERCHANT_ID, Employee.Role.CASHIER);
    }

    private void bothExist() {
        when(locationRepository.findById(location.getId())).thenReturn(Optional.of(location));
        when(employeeRepository.findById(cashier.getId())).thenReturn(Optional.of(cashier));
    }

    private void saveReturnsArgument() {
        when(assignmentRepository.save(any(EmployeeLocation.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    @DisplayName("Asigna un empleado a un local")
    void assignCreatesActiveAssignment() {
        bothExist();
        when(assignmentRepository.findByEmployeeIdAndBusinessLocationId(cashier.getId(), location.getId()))
                .thenReturn(Optional.empty());
        saveReturnsArgument();

        EmployeeLocationResponseDTO result = service.assign(location.getId(), cashier.getId());

        assertTrue(result.active());
        assertEquals("Santiago Mendoza", result.employeeName());
        assertEquals("CASHIER", result.employeeRole());
        assertEquals("RST-001", result.locationCode());
    }

    @Test
    @DisplayName("Reactiva una asignación anterior en vez de crear otra")
    void assignReactivatesPreviousAssignment() {
        bothExist();
        EmployeeLocation previous = new EmployeeLocation(cashier, location);
        previous.deactivate();
        when(assignmentRepository.findByEmployeeIdAndBusinessLocationId(cashier.getId(), location.getId()))
                .thenReturn(Optional.of(previous));
        saveReturnsArgument();

        EmployeeLocationResponseDTO result = service.assign(location.getId(), cashier.getId());

        assertTrue(previous.isActive());
        assertEquals(previous.getId(), result.id());
    }

    @Test
    @DisplayName("No asigna dos veces al mismo empleado en el mismo local")
    void assignFailsWhenAlreadyAssigned() {
        bothExist();
        when(assignmentRepository.findByEmployeeIdAndBusinessLocationId(cashier.getId(), location.getId()))
                .thenReturn(Optional.of(new EmployeeLocation(cashier, location)));

        assertThrows(DuplicateEmployeeAssignmentException.class,
                () -> service.assign(location.getId(), cashier.getId()));
        verify(assignmentRepository, never()).save(any());
    }

    @Test
    @DisplayName("No asigna si el local no existe")
    void assignFailsWhenLocationDoesNotExist() {
        UUID id = UUID.randomUUID();
        when(locationRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(BusinessLocationNotFoundException.class, () -> service.assign(id, cashier.getId()));
    }

    @Test
    @DisplayName("No asigna si el empleado no existe")
    void assignFailsWhenEmployeeDoesNotExist() {
        UUID id = UUID.randomUUID();
        when(locationRepository.findById(location.getId())).thenReturn(Optional.of(location));
        when(employeeRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(EmployeeNotFoundException.class, () -> service.assign(location.getId(), id));
    }

    @Test
    @DisplayName("No asigna empleados a un local cerrado")
    void assignFailsWhenLocationIsClosed() {
        location.close();
        bothExist();

        assertThrows(IllegalStateException.class, () -> service.assign(location.getId(), cashier.getId()));
        verify(assignmentRepository, never()).save(any());
    }

    @Test
    @DisplayName("No asigna un empleado inactivo")
    void assignFailsWhenEmployeeIsInactive() {
        cashier.deactivate();
        bothExist();

        assertThrows(IllegalStateException.class, () -> service.assign(location.getId(), cashier.getId()));
        verify(assignmentRepository, never()).save(any());
    }

    @Test
    @DisplayName("No asigna un empleado de otro comercio")
    void assignFailsWhenMerchantsDiffer() {
        Employee outsider = new Employee(null, "Laura Gómez", "laura@otro.co", UUID.randomUUID(), Employee.Role.CASHIER);
        when(locationRepository.findById(location.getId())).thenReturn(Optional.of(location));
        when(employeeRepository.findById(outsider.getId())).thenReturn(Optional.of(outsider));

        assertThrows(InvalidEmployeeLocationAssignmentException.class,
                () -> service.assign(location.getId(), outsider.getId()));
        verify(assignmentRepository, never()).save(any());
    }

    @Test
    @DisplayName("Lista los empleados activos de un local")
    void listReturnsActiveAssignments() {
        when(locationRepository.existsById(location.getId())).thenReturn(true);
        when(assignmentRepository.findByBusinessLocationIdAndActiveTrueOrderByAssignedAtAsc(location.getId()))
                .thenReturn(List.of(new EmployeeLocation(cashier, location)));

        List<EmployeeLocationResponseDTO> result = service.listByLocation(location.getId());

        assertEquals(1, result.size());
        assertEquals(cashier.getId(), result.get(0).employeeId());
    }

    @Test
    @DisplayName("No lista empleados de un local que no existe")
    void listFailsWhenLocationDoesNotExist() {
        UUID id = UUID.randomUUID();
        when(locationRepository.existsById(id)).thenReturn(false);

        assertThrows(BusinessLocationNotFoundException.class, () -> service.listByLocation(id));
    }

    @Test
    @DisplayName("Retira a un empleado y conserva la asignación como historial")
    void unassignDeactivatesAssignment() {
        EmployeeLocation assignment = new EmployeeLocation(cashier, location);
        when(assignmentRepository.findByEmployeeIdAndBusinessLocationId(cashier.getId(), location.getId()))
                .thenReturn(Optional.of(assignment));
        saveReturnsArgument();

        EmployeeLocationResponseDTO result = service.unassign(location.getId(), cashier.getId());

        assertFalse(result.active());
        verify(assignmentRepository, never()).delete(any());
    }

    @Test
    @DisplayName("No retira a un empleado que no está asignado")
    void unassignFailsWhenNotAssigned() {
        EmployeeLocation previous = new EmployeeLocation(cashier, location);
        previous.deactivate();
        when(assignmentRepository.findByEmployeeIdAndBusinessLocationId(cashier.getId(), location.getId()))
                .thenReturn(Optional.of(previous));

        assertThrows(EmployeeAssignmentNotFoundException.class,
                () -> service.unassign(location.getId(), cashier.getId()));
    }
}
