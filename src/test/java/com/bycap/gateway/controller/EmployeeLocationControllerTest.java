package com.bycap.gateway.controller;

import com.bycap.gateway.dto.EmployeeLocationResponseDTO;
import com.bycap.gateway.exception.DuplicateEmployeeAssignmentException;
import com.bycap.gateway.exception.EmployeeAssignmentNotFoundException;
import com.bycap.gateway.exception.InvalidEmployeeLocationAssignmentException;
import com.bycap.gateway.service.EmployeeLocationService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas de la API de asignación de empleados a locales: códigos HTTP y mensajes.
 */
@WebMvcTest(EmployeeLocationController.class)
class EmployeeLocationControllerTest {

    private static final UUID LOCATION_ID = UUID.randomUUID();
    private static final UUID EMPLOYEE_ID = UUID.randomUUID();

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private EmployeeLocationService assignmentService;

    private EmployeeLocationResponseDTO sample(boolean active) {
        return new EmployeeLocationResponseDTO(UUID.randomUUID(), EMPLOYEE_ID, "Santiago Mendoza",
                "santiago@bycap.io", "CASHIER", LOCATION_ID, "RST-001", "Restaurante El Rancho",
                LocalDateTime.now(), active);
    }

    @Test
    @DisplayName("POST asigna al empleado y responde 201")
    void assignReturns201() throws Exception {
        when(assignmentService.assign(LOCATION_ID, EMPLOYEE_ID)).thenReturn(sample(true));

        mockMvc.perform(post("/api/locations/{l}/employees/{e}", LOCATION_ID, EMPLOYEE_ID))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.employeeName").value("Santiago Mendoza"))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    @DisplayName("POST de un empleado ya asignado responde 409")
    void assignDuplicateReturns409() throws Exception {
        when(assignmentService.assign(LOCATION_ID, EMPLOYEE_ID))
                .thenThrow(new DuplicateEmployeeAssignmentException("Santiago Mendoza", "RST-001"));

        mockMvc.perform(post("/api/locations/{l}/employees/{e}", LOCATION_ID, EMPLOYEE_ID))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("ya trabaja en el local RST-001")));
    }

    @Test
    @DisplayName("POST de un empleado de otro comercio responde 400")
    void assignFromOtherMerchantReturns400() throws Exception {
        when(assignmentService.assign(LOCATION_ID, EMPLOYEE_ID))
                .thenThrow(new InvalidEmployeeLocationAssignmentException("El empleado y el local pertenecen a comercios distintos."));

        mockMvc.perform(post("/api/locations/{l}/employees/{e}", LOCATION_ID, EMPLOYEE_ID))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST con un id mal escrito responde 400 y no llama al servicio")
    void assignWithMalformedIdReturns400() throws Exception {
        mockMvc.perform(post("/api/locations/{l}/employees/{e}", LOCATION_ID, "no-es-un-id"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("no-es-un-id")));
        verify(assignmentService, never()).assign(any(), any());
    }

    @Test
    @DisplayName("GET lista los empleados del local")
    void listReturnsAssignments() throws Exception {
        when(assignmentService.listByLocation(LOCATION_ID)).thenReturn(List.of(sample(true)));

        mockMvc.perform(get("/api/locations/{l}/employees", LOCATION_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].locationCode").value("RST-001"));
    }

    @Test
    @DisplayName("DELETE retira al empleado y responde con la asignación inactiva")
    void unassignReturnsInactiveAssignment() throws Exception {
        when(assignmentService.unassign(LOCATION_ID, EMPLOYEE_ID)).thenReturn(sample(false));

        mockMvc.perform(delete("/api/locations/{l}/employees/{e}", LOCATION_ID, EMPLOYEE_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    @DisplayName("DELETE de un empleado no asignado responde 404")
    void unassignNotAssignedReturns404() throws Exception {
        when(assignmentService.unassign(LOCATION_ID, EMPLOYEE_ID)).thenThrow(new EmployeeAssignmentNotFoundException());

        mockMvc.perform(delete("/api/locations/{l}/employees/{e}", LOCATION_ID, EMPLOYEE_ID))
                .andExpect(status().isNotFound());
    }
}
