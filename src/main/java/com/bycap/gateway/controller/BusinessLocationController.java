package com.bycap.gateway.controller;

import com.bycap.gateway.dto.BusinessLocationResponseDTO;
import com.bycap.gateway.dto.ChangeLocationStatusDTO;
import com.bycap.gateway.dto.CreateBusinessLocationDTO;
import com.bycap.gateway.dto.UpdateBusinessLocationDTO;
import com.bycap.gateway.model.BusinessType;
import com.bycap.gateway.model.LocationStatus;
import com.bycap.gateway.service.BusinessLocationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * API REST para administrar los locales de un comercio.
 *
 * <p>GRASP: Controller, recibe las peticiones HTTP y las delega al servicio.
 * SOLID: SRP, no tiene reglas de negocio.</p>
 */
@RestController
@RequestMapping("/api")
public class BusinessLocationController {

    private final BusinessLocationService locationService;

    /**
     * Crea el controlador con el servicio de locales.
     *
     * @param locationService servicio de locales
     */
    public BusinessLocationController(BusinessLocationService locationService) {
        this.locationService = locationService;
    }

    /**
     * Registra un local en un comercio.
     *
     * @param merchantId id del comercio
     * @param dto        datos del local
     * @return local creado con código 201
     */
    @PostMapping("/merchants/{merchantId}/locations")
    public ResponseEntity<BusinessLocationResponseDTO> create(@PathVariable("merchantId") UUID merchantId,
                                                              @Valid @RequestBody CreateBusinessLocationDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(locationService.create(merchantId, dto));
    }

    /**
     * Lista los locales de un comercio.
     *
     * @param merchantId   id del comercio
     * @param status       filtro opcional por estado
     * @param businessType filtro opcional por tipo de negocio
     * @return locales del comercio
     */
    @GetMapping("/merchants/{merchantId}/locations")
    public ResponseEntity<List<BusinessLocationResponseDTO>> list(
            @PathVariable("merchantId") UUID merchantId,
            @RequestParam(value = "status", required = false) LocationStatus status,
            @RequestParam(value = "businessType", required = false) BusinessType businessType) {
        return ResponseEntity.ok(locationService.listByMerchant(merchantId, status, businessType));
    }

    /**
     * Devuelve los tipos de negocio disponibles para un local.
     *
     * @return tipos de negocio
     */
    @GetMapping("/locations/types")
    public ResponseEntity<List<BusinessType>> types() {
        return ResponseEntity.ok(locationService.getBusinessTypes());
    }

    /**
     * Consulta un local por su id.
     *
     * @param locationId id del local
     * @return datos del local
     */
    @GetMapping("/locations/{locationId}")
    public ResponseEntity<BusinessLocationResponseDTO> get(@PathVariable("locationId") UUID locationId) {
        return ResponseEntity.ok(locationService.getById(locationId));
    }

    /**
     * Edita los datos de un local.
     *
     * @param locationId id del local
     * @param dto        datos nuevos
     * @return local actualizado
     */
    @PutMapping("/locations/{locationId}")
    public ResponseEntity<BusinessLocationResponseDTO> update(@PathVariable("locationId") UUID locationId,
                                                              @Valid @RequestBody UpdateBusinessLocationDTO dto) {
        return ResponseEntity.ok(locationService.update(locationId, dto));
    }

    /**
     * Cambia el estado de un local (activar, desactivar o cerrar).
     *
     * @param locationId id del local
     * @param dto        nuevo estado
     * @return local con el estado actualizado
     */
    @PatchMapping("/locations/{locationId}/status")
    public ResponseEntity<BusinessLocationResponseDTO> changeStatus(@PathVariable("locationId") UUID locationId,
                                                                    @Valid @RequestBody ChangeLocationStatusDTO dto) {
        return ResponseEntity.ok(locationService.changeStatus(locationId, dto.status()));
    }
}
