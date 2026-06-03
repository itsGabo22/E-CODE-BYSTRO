package com.ecodebystro.integration;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ecodebystro.BaseIntegrationTest;
import com.ecodebystro.application.service.ReporteService;
import com.ecodebystro.domain.enums.OrderStatus;
import com.ecodebystro.domain.repository.DetallePedidoRepository;
import com.ecodebystro.presentation.dto.response.ActividadResponseDTO;
import com.ecodebystro.presentation.dto.response.ReporteVentasDTO;
import java.time.LocalDate;
import java.util.Collections;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Tests de integración para ReporteController.
 * Valida acceso exclusivo de ADMIN. Cualquier otro rol recibe 403 Forbidden.
 */
class ReporteControllerTest extends BaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ReporteService reporteService;

    @MockBean
    private DetallePedidoRepository detallePedidoRepository;

    // ─── ADMIN: Acceso permitido ───────────────────────────────────────────────

    @Test
    @WithMockUser(username = "admin@bystro.com", roles = "ADMIN")
    void testAdminObtieneReporteVentas() throws Exception {
        ReporteVentasDTO reporte = ReporteVentasDTO.builder()
                .fecha(LocalDate.of(2026, 6, 2))
                .totalRecaudado(125000.0)
                .cantidadPedidos(8L)
                .topProductos(Collections.emptyList())
                .pedidosPorHora(Collections.emptyMap())
                .build();

        when(reporteService.generarReporteDiario(any(LocalDate.class))).thenReturn(reporte);

        mockMvc.perform(get("/api/reportes/ventas")
                        .param("fecha", "2026-06-02")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRecaudado").value(125000.0))
                .andExpect(jsonPath("$.cantidadPedidos").value(8));
    }

    @Test
    @WithMockUser(username = "admin@bystro.com", roles = "ADMIN")
    void testAdminObtieneActividad() throws Exception {
        ActividadResponseDTO actividad = ActividadResponseDTO.builder()
                .pedidosActivosPorEstado(Map.of(
                        OrderStatus.PENDING_PAYMENT, 3L,
                        OrderStatus.PREPARING, 2L,
                        OrderStatus.READY, 1L
                ))
                .build();

        when(reporteService.obtenerActividad()).thenReturn(actividad);

        mockMvc.perform(get("/api/reportes/actividad")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pedidosActivosPorEstado.PENDING_PAYMENT").value(3))
                .andExpect(jsonPath("$.pedidosActivosPorEstado.PREPARING").value(2))
                .andExpect(jsonPath("$.pedidosActivosPorEstado.READY").value(1));
    }

    @Test
    @WithMockUser(username = "admin@bystro.com", roles = "ADMIN")
    void testAdminObtieneTopProductos() throws Exception {
        when(detallePedidoRepository.findTopProductosByFecha(any(LocalDate.class), any(Pageable.class)))
                .thenReturn(Collections.emptyList());

        mockMvc.perform(get("/api/reportes/productos/top")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    // ─── NO-ADMIN: Acceso denegado (403) ─────────────────────────────────────

    @Test
    @WithMockUser(username = "cocinero@bystro.com", roles = "COCINERO")
    void testCocineroRecibe403EnReporteVentas() throws Exception {
        mockMvc.perform(get("/api/reportes/ventas")
                        .param("fecha", "2026-06-02")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "mesero@bystro.com", roles = "MESERO")
    void testMeseroRecibe403EnActividad() throws Exception {
        mockMvc.perform(get("/api/reportes/actividad")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "comensal@bystro.com", roles = "COMENSAL")
    void testComensalRecibe403EnTopProductos() throws Exception {
        mockMvc.perform(get("/api/reportes/productos/top")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());
    }

    // ─── SIN AUTENTICACION: 401 ───────────────────────────────────────────────

    @Test
    void testSinAutenticacionRecibe401EnReportes() throws Exception {
        mockMvc.perform(get("/api/reportes/ventas")
                        .param("fecha", "2026-06-02"))
                .andExpect(status().isUnauthorized());
    }
}
