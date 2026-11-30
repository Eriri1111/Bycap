package com.bycap.gateway.controller;

import com.bycap.gateway.dto.BusinessLocationResponseDTO;
import com.bycap.gateway.exception.BusinessLocationNotFoundException;
import com.bycap.gateway.exception.DuplicateLocationCodeException;
import com.bycap.gateway.model.BusinessType;
import com.bycap.gateway.model.LocationStatus;
import com.bycap.gateway.service.BusinessLocationService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas de la API de locales: códigos HTTP y mensajes de error.
 */
@WebMvcTest(BusinessLocationController.class)
class BusinessLocationControllerTest {

    private static final UUID MERCHANT_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final String VALID_BODY = """
            {"name":"Restaurante El Rancho","code":"RST-001","businessType":"RESTAURANT","city":"Valledupar"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private BusinessLocationService locationService;

    private BusinessLocationResponseDTO sampleResponse() {
        return new BusinessLocationResponseDTO(UUID.randomUUID(), MERCHANT_ID, "Restaurante El Rancho", "RST-001",
                BusinessType.RESTAURANT, null, "Valledupar", null, "Colombia", null, null,
                LocationStatus.ACTIVE, true, LocalDateTime.now(), LocalDateTime.now());
    }

    @Test
    @DisplayName("POST con datos válidos responde 201 con el local creado")
    void createReturns201() throws Exception {
        when(locationService.create(eq(MERCHANT_ID), any())).thenReturn(sampleResponse());

        mockMvc.perform(post("/api/merchants/{id}/locations", MERCHANT_ID)
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("RST-001"))
                .andExpect(jsonPath("$.businessType").value("RESTAURANT"));
    }

    @Test
    @DisplayName("POST con campos inválidos responde 400 y no llama al servicio")
    void createWithInvalidFieldsReturns400() throws Exception {
        String body = """
                {"name":"","code":"A B","businessType":"STORE","email":"correo-malo"}
                """;

        mockMvc.perform(post("/api/merchants/{id}/locations", MERCHANT_ID)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("El nombre del local es obligatorio.")))
                .andExpect(jsonPath("$.message", containsString("solo puede tener letras, números y guiones")))
                .andExpect(jsonPath("$.message", containsString("El correo del local no tiene un formato válido.")));
        verify(locationService, never()).create(any(), any());
    }

    @Test
    @DisplayName("POST con un tipo de negocio que no existe responde 400")
    void createWithUnknownBusinessTypeReturns400() throws Exception {
        String body = """
                {"name":"Hotel Central","code":"HTL-001","businessType":"NAVE_ESPACIAL"}
                """;

        mockMvc.perform(post("/api/merchants/{id}/locations", MERCHANT_ID)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Tipos de negocio permitidos")));
    }

    @Test
    @DisplayName("POST con un código repetido responde 409")
    void createWithDuplicateCodeReturns409() throws Exception {
        when(locationService.create(eq(MERCHANT_ID), any())).thenThrow(new DuplicateLocationCodeException("RST-001"));

        mockMvc.perform(post("/api/merchants/{id}/locations", MERCHANT_ID)
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("RST-001")));
    }

    @Test
    @DisplayName("GET de un local que no existe responde 404")
    void getUnknownLocationReturns404() throws Exception {
        UUID id = UUID.randomUUID();
        when(locationService.getById(id)).thenThrow(new BusinessLocationNotFoundException(id));

        mockMvc.perform(get("/api/locations/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET con un estado que no existe en el filtro responde 400")
    void listWithUnknownStatusReturns400() throws Exception {
        mockMvc.perform(get("/api/merchants/{id}/locations", MERCHANT_ID).param("status", "FOO"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("PATCH sobre un local cerrado responde 422")
    void changeStatusOfClosedLocationReturns422() throws Exception {
        UUID id = UUID.randomUUID();
        when(locationService.changeStatus(id, LocationStatus.ACTIVE))
                .thenThrow(new IllegalStateException("Un local cerrado no puede cambiar de estado."));

        mockMvc.perform(patch("/api/locations/{id}/status", id)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"ACTIVE\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("Un local cerrado no puede cambiar de estado."));
    }

    @Test
    @DisplayName("GET de tipos de negocio responde la lista de tipos")
    void typesReturnsBusinessTypes() throws Exception {
        when(locationService.getBusinessTypes()).thenReturn(List.of(BusinessType.values()));

        mockMvc.perform(get("/api/locations/types"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0]").value(BusinessType.values()[0].name()));
    }
}
