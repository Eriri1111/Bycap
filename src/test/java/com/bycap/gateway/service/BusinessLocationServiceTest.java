package com.bycap.gateway.service;

import com.bycap.gateway.dao.BusinessLocationRepository;
import com.bycap.gateway.dao.EmployeeLocationRepository;
import com.bycap.gateway.dao.MerchantRepository;
import com.bycap.gateway.dto.BusinessLocationResponseDTO;
import com.bycap.gateway.dto.CreateBusinessLocationDTO;
import com.bycap.gateway.dto.UpdateBusinessLocationDTO;
import com.bycap.gateway.exception.BusinessLocationNotFoundException;
import com.bycap.gateway.exception.DuplicateLocationCodeException;
import com.bycap.gateway.exception.MerchantNotFoundException;
import com.bycap.gateway.model.BusinessLocation;
import com.bycap.gateway.model.BusinessType;
import com.bycap.gateway.model.Employee;
import com.bycap.gateway.model.EmployeeLocation;
import com.bycap.gateway.model.LocationStatus;
import com.bycap.gateway.model.Merchant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Pruebas unitarias de BusinessLocationService (administrar locales).
 */
@ExtendWith(MockitoExtension.class)
class BusinessLocationServiceTest {

    private static final UUID MERCHANT_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @Mock
    private BusinessLocationRepository locationRepository;

    @Mock
    private MerchantRepository merchantRepository;

    @Mock
    private EmployeeLocationRepository assignmentRepository;

    private BusinessLocationService service;
    private Merchant merchant;

    @BeforeEach
    void setUp() {
        service = new BusinessLocationService(locationRepository, merchantRepository, assignmentRepository);
        merchant = new Merchant(MERCHANT_ID, "Bycap S.A.S.", "Bycap", "900123456-1", "admin@bycap.io", null);
    }

    private CreateBusinessLocationDTO restaurant(String code) {
        return new CreateBusinessLocationDTO("Restaurante El Rancho", code, BusinessType.RESTAURANT,
                "Calle 16 #9-20", "Valledupar", "Cesar", null, "3001234567", "rancho@bycap.io");
    }

    private BusinessLocation existingLocation() {
        return new BusinessLocation(null, merchant, "Estación Norte", "GAS-001", BusinessType.GAS_STATION,
                null, "Valledupar", null, null, null, null);
    }

    private void saveReturnsArgument() {
        when(locationRepository.save(any(BusinessLocation.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    @DisplayName("Registra un local y guarda el código en mayúsculas")
    void createSavesLocationWithUppercaseCode() {
        when(merchantRepository.findById(MERCHANT_ID)).thenReturn(Optional.of(merchant));
        when(locationRepository.existsByMerchantIdAndCodeIgnoreCase(MERCHANT_ID, "RST-001")).thenReturn(false);
        saveReturnsArgument();

        BusinessLocationResponseDTO result = service.create(MERCHANT_ID, restaurant(" rst-001 "));

        assertEquals("RST-001", result.code());
        assertEquals(BusinessType.RESTAURANT, result.businessType());
        assertEquals(LocationStatus.ACTIVE, result.status());
        assertEquals(MERCHANT_ID, result.merchantId());
        assertTrue(result.operational());
    }

    @Test
    @DisplayName("Convierte los campos opcionales vacíos en nulos y usa Colombia por defecto")
    void createCleansBlankOptionalFields() {
        when(merchantRepository.findById(MERCHANT_ID)).thenReturn(Optional.of(merchant));
        saveReturnsArgument();
        CreateBusinessLocationDTO dto = new CreateBusinessLocationDTO("Tienda Centro", "TDA-001",
                BusinessType.STORE, "  ", "", null, " ", "", "");

        BusinessLocationResponseDTO result = service.create(MERCHANT_ID, dto);

        assertNull(result.address());
        assertNull(result.city());
        assertNull(result.email());
        assertEquals("Colombia", result.country());
    }

    @Test
    @DisplayName("No registra el local si el comercio no existe")
    void createFailsWhenMerchantDoesNotExist() {
        when(merchantRepository.findById(MERCHANT_ID)).thenReturn(Optional.empty());

        assertThrows(MerchantNotFoundException.class, () -> service.create(MERCHANT_ID, restaurant("RST-001")));
        verify(locationRepository, never()).save(any());
    }

    @Test
    @DisplayName("No registra el local si el comercio no está activo")
    void createFailsWhenMerchantIsInactive() {
        merchant.deactivate();
        when(merchantRepository.findById(MERCHANT_ID)).thenReturn(Optional.of(merchant));

        assertThrows(IllegalStateException.class, () -> service.create(MERCHANT_ID, restaurant("RST-001")));
        verify(locationRepository, never()).save(any());
    }

    @Test
    @DisplayName("No registra el local si el código ya existe en el comercio")
    void createFailsWhenCodeIsDuplicated() {
        when(merchantRepository.findById(MERCHANT_ID)).thenReturn(Optional.of(merchant));
        when(locationRepository.existsByMerchantIdAndCodeIgnoreCase(MERCHANT_ID, "RST-001")).thenReturn(true);

        assertThrows(DuplicateLocationCodeException.class, () -> service.create(MERCHANT_ID, restaurant("rst-001")));
        verify(locationRepository, never()).save(any());
    }

    @Test
    @DisplayName("Lista los locales aplicando los filtros recibidos")
    void listPassesFiltersToRepository() {
        when(merchantRepository.existsById(MERCHANT_ID)).thenReturn(true);
        when(locationRepository.search(MERCHANT_ID, LocationStatus.ACTIVE, BusinessType.GAS_STATION))
                .thenReturn(List.of(existingLocation()));

        List<BusinessLocationResponseDTO> result =
                service.listByMerchant(MERCHANT_ID, LocationStatus.ACTIVE, BusinessType.GAS_STATION);

        assertEquals(1, result.size());
        assertEquals("GAS-001", result.get(0).code());
    }

    @Test
    @DisplayName("No lista locales de un comercio que no existe")
    void listFailsWhenMerchantDoesNotExist() {
        when(merchantRepository.existsById(MERCHANT_ID)).thenReturn(false);

        assertThrows(MerchantNotFoundException.class, () -> service.listByMerchant(MERCHANT_ID, null, null));
    }

    @Test
    @DisplayName("Avisa cuando se busca un local que no existe")
    void getByIdFailsWhenLocationDoesNotExist() {
        UUID id = UUID.randomUUID();
        when(locationRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(BusinessLocationNotFoundException.class, () -> service.getById(id));
    }

    @Test
    @DisplayName("Edita solo los campos enviados y conserva el código")
    void updateChangesOnlyGivenFields() {
        BusinessLocation location = existingLocation();
        when(locationRepository.findById(location.getId())).thenReturn(Optional.of(location));
        saveReturnsArgument();
        UpdateBusinessLocationDTO dto = new UpdateBusinessLocationDTO("Estación Norte 24h", null,
                null, null, "Cesar", null, null, null);

        BusinessLocationResponseDTO result = service.update(location.getId(), dto);

        assertEquals("Estación Norte 24h", result.name());
        assertEquals("Cesar", result.department());
        assertEquals("Valledupar", result.city());
        assertEquals(BusinessType.GAS_STATION, result.businessType());
        assertEquals("GAS-001", result.code());
    }

    @Test
    @DisplayName("No permite editar un local cerrado")
    void updateFailsWhenLocationIsClosed() {
        BusinessLocation location = existingLocation();
        location.close();
        when(locationRepository.findById(location.getId())).thenReturn(Optional.of(location));
        UpdateBusinessLocationDTO dto = new UpdateBusinessLocationDTO("Otro nombre", null,
                null, null, null, null, null, null);

        assertThrows(IllegalStateException.class, () -> service.update(location.getId(), dto));
        verify(locationRepository, never()).save(any());
    }

    @Test
    @DisplayName("Desactiva y vuelve a activar un local")
    void changeStatusDeactivatesAndActivates() {
        BusinessLocation location = existingLocation();
        when(locationRepository.findById(location.getId())).thenReturn(Optional.of(location));
        saveReturnsArgument();

        BusinessLocationResponseDTO inactive = service.changeStatus(location.getId(), LocationStatus.INACTIVE);
        assertEquals(LocationStatus.INACTIVE, inactive.status());
        assertFalse(inactive.operational());

        BusinessLocationResponseDTO active = service.changeStatus(location.getId(), LocationStatus.ACTIVE);
        assertEquals(LocationStatus.ACTIVE, active.status());
        assertTrue(active.operational());
    }

    @Test
    @DisplayName("Cierra un local")
    void changeStatusClosesLocation() {
        BusinessLocation location = existingLocation();
        when(locationRepository.findById(location.getId())).thenReturn(Optional.of(location));
        saveReturnsArgument();

        BusinessLocationResponseDTO result = service.changeStatus(location.getId(), LocationStatus.CLOSED);

        assertEquals(LocationStatus.CLOSED, result.status());
    }

    @Test
    @DisplayName("Al cerrar un local se retiran todos sus empleados")
    void closingLocationDeactivatesItsAssignments() {
        BusinessLocation location = existingLocation();
        Employee cashier = new Employee(null, "Santiago Mendoza", "santiago@bycap.io", MERCHANT_ID, Employee.Role.CASHIER);
        EmployeeLocation assignment = new EmployeeLocation(cashier, location);
        when(locationRepository.findById(location.getId())).thenReturn(Optional.of(location));
        when(assignmentRepository.findByBusinessLocationIdAndActiveTrueOrderByAssignedAtAsc(location.getId()))
                .thenReturn(List.of(assignment));
        saveReturnsArgument();

        service.changeStatus(location.getId(), LocationStatus.CLOSED);

        assertFalse(assignment.isActive());
    }

    @Test
    @DisplayName("Desactivar un local no retira a sus empleados")
    void deactivatingLocationKeepsItsAssignments() {
        BusinessLocation location = existingLocation();
        when(locationRepository.findById(location.getId())).thenReturn(Optional.of(location));
        saveReturnsArgument();

        service.changeStatus(location.getId(), LocationStatus.INACTIVE);

        verifyNoInteractions(assignmentRepository);
    }

    @Test
    @DisplayName("Un local cerrado no puede pasar a ningún otro estado")
    void changeStatusFailsWhenLocationIsClosed() {
        BusinessLocation location = existingLocation();
        location.close();
        when(locationRepository.findById(location.getId())).thenReturn(Optional.of(location));

        assertThrows(IllegalStateException.class,
                () -> service.changeStatus(location.getId(), LocationStatus.INACTIVE));
        assertThrows(IllegalStateException.class,
                () -> service.changeStatus(location.getId(), LocationStatus.ACTIVE));
        verify(locationRepository, never()).save(any());
    }

    @Test
    @DisplayName("Rechaza un cambio de estado sin estado")
    void changeStatusRejectsNullStatus() {
        UUID id = UUID.randomUUID();

        assertThrows(IllegalArgumentException.class, () -> service.changeStatus(id, null));
        verifyNoInteractions(locationRepository);
    }

    @Test
    @DisplayName("Devuelve todos los tipos de negocio disponibles")
    void getBusinessTypesReturnsAllTypes() {
        assertEquals(List.of(BusinessType.values()), service.getBusinessTypes());
    }

    @Test
    @DisplayName("Guarda el local asociado al comercio correcto")
    void createAssociatesLocationWithMerchant() {
        when(merchantRepository.findById(MERCHANT_ID)).thenReturn(Optional.of(merchant));
        saveReturnsArgument();
        ArgumentCaptor<BusinessLocation> captor = ArgumentCaptor.forClass(BusinessLocation.class);

        service.create(MERCHANT_ID, restaurant("RST-002"));

        verify(locationRepository).save(captor.capture());
        assertSame(merchant, captor.getValue().getMerchant());
    }
}
