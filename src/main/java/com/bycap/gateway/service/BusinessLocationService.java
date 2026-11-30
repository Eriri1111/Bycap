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
import com.bycap.gateway.model.EmployeeLocation;
import com.bycap.gateway.model.LocationStatus;
import com.bycap.gateway.model.Merchant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Caso de uso "administrar locales": registrar, consultar, editar y cambiar
 * el estado de los locales (tiendas, restaurantes, gasolineras...) de un comercio.
 *
 * <p>GRASP: Controller del caso de uso y Pure Fabrication.
 * SOLID: SRP, solo coordina las reglas de los locales; DIP, depende de los
 * repositorios que Spring le inyecta.</p>
 */
@Service
public class BusinessLocationService {

    private final BusinessLocationRepository locationRepository;
    private final MerchantRepository merchantRepository;
    private final EmployeeLocationRepository assignmentRepository;

    /**
     * Crea el servicio con sus repositorios.
     *
     * @param locationRepository   repositorio de locales
     * @param merchantRepository   repositorio de comercios
     * @param assignmentRepository repositorio de asignaciones de empleados
     */
    public BusinessLocationService(BusinessLocationRepository locationRepository,
                                   MerchantRepository merchantRepository,
                                   EmployeeLocationRepository assignmentRepository) {
        this.locationRepository = locationRepository;
        this.merchantRepository = merchantRepository;
        this.assignmentRepository = assignmentRepository;
    }

    /**
     * Registra un local nuevo en un comercio activo.
     *
     * @param merchantId id del comercio dueño del local
     * @param dto        datos del local
     * @return local registrado
     * @throws MerchantNotFoundException      si el comercio no existe
     * @throws IllegalStateException          si el comercio no está activo
     * @throws DuplicateLocationCodeException si el código ya existe en ese comercio
     */
    @Transactional
    public BusinessLocationResponseDTO create(UUID merchantId, CreateBusinessLocationDTO dto) {
        Merchant merchant = merchantRepository.findById(merchantId)
                .orElseThrow(() -> new MerchantNotFoundException(merchantId));
        if (!merchant.isOperational()) {
            throw new IllegalStateException("Solo se pueden registrar locales en comercios activos.");
        }

        String code = dto.code().trim().toUpperCase();
        if (locationRepository.existsByMerchantIdAndCodeIgnoreCase(merchantId, code)) {
            throw new DuplicateLocationCodeException(code);
        }

        BusinessLocation location = new BusinessLocation(
                null, merchant, dto.name(), code, dto.businessType(),
                clean(dto.address()), clean(dto.city()), clean(dto.department()),
                clean(dto.country()), clean(dto.phone()), clean(dto.email()));
        return BusinessLocationResponseDTO.from(locationRepository.save(location));
    }

    /**
     * Lista los locales de un comercio, con filtros opcionales.
     *
     * @param merchantId   id del comercio
     * @param status       estado por el que filtrar, o {@code null}
     * @param businessType tipo de negocio por el que filtrar, o {@code null}
     * @return locales del comercio ordenados por nombre
     * @throws MerchantNotFoundException si el comercio no existe
     */
    @Transactional(readOnly = true)
    public List<BusinessLocationResponseDTO> listByMerchant(UUID merchantId, LocationStatus status,
                                                            BusinessType businessType) {
        if (!merchantRepository.existsById(merchantId)) {
            throw new MerchantNotFoundException(merchantId);
        }
        return locationRepository.search(merchantId, status, businessType).stream()
                .map(BusinessLocationResponseDTO::from)
                .toList();
    }

    /**
     * Busca un local por su id.
     *
     * @param locationId id del local
     * @return datos del local
     * @throws BusinessLocationNotFoundException si el local no existe
     */
    @Transactional(readOnly = true)
    public BusinessLocationResponseDTO getById(UUID locationId) {
        return BusinessLocationResponseDTO.from(findLocation(locationId));
    }

    /**
     * Edita los datos de un local; el código no se puede cambiar.
     *
     * @param locationId id del local
     * @param dto        datos nuevos; los campos nulos no se modifican
     * @return local actualizado
     * @throws BusinessLocationNotFoundException si el local no existe
     * @throws IllegalStateException             si el local está cerrado
     */
    @Transactional
    public BusinessLocationResponseDTO update(UUID locationId, UpdateBusinessLocationDTO dto) {
        BusinessLocation location = findLocation(locationId);
        if (location.getStatus() == LocationStatus.CLOSED) {
            throw new IllegalStateException("Un local cerrado no se puede editar.");
        }
        location.updateInfo(dto.name(), dto.businessType(), dto.address(), dto.city(),
                dto.department(), dto.country(), dto.phone(), dto.email());
        return BusinessLocationResponseDTO.from(locationRepository.save(location));
    }

    /**
     * Cambia el estado de un local; al cerrarlo se retiran sus empleados
     * y ya no puede cambiar de estado.
     *
     * @param locationId id del local
     * @param newStatus  nuevo estado
     * @return local con el estado actualizado
     * @throws BusinessLocationNotFoundException si el local no existe
     * @throws IllegalArgumentException          si el estado es nulo
     * @throws IllegalStateException             si el local está cerrado
     */
    @Transactional
    public BusinessLocationResponseDTO changeStatus(UUID locationId, LocationStatus newStatus) {
        if (newStatus == null) {
            throw new IllegalArgumentException("El estado del local es obligatorio.");
        }
        BusinessLocation location = findLocation(locationId);
        if (location.getStatus() == LocationStatus.CLOSED) {
            throw new IllegalStateException("Un local cerrado no puede cambiar de estado.");
        }
        switch (newStatus) {
            case ACTIVE -> location.activate();
            case INACTIVE -> location.deactivate();
            case CLOSED -> {
                location.close();
                assignmentRepository.findByBusinessLocationIdAndActiveTrueOrderByAssignedAtAsc(locationId)
                        .forEach(EmployeeLocation::deactivate);
            }
        }
        return BusinessLocationResponseDTO.from(locationRepository.save(location));
    }

    /**
     * Devuelve los tipos de negocio que puede tener un local.
     *
     * @return tipos de negocio disponibles
     */
    public List<BusinessType> getBusinessTypes() {
        return List.of(BusinessType.values());
    }

    private BusinessLocation findLocation(UUID locationId) {
        return locationRepository.findById(locationId)
                .orElseThrow(() -> new BusinessLocationNotFoundException(locationId));
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
