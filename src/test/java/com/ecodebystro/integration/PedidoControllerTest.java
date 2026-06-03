package com.ecodebystro.integration;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ecodebystro.BaseIntegrationTest;
import com.ecodebystro.application.service.PedidoService;
import com.ecodebystro.domain.enums.MetodoPago;
import com.ecodebystro.domain.enums.OrderStatus;
import com.ecodebystro.domain.enums.Rol;
import com.ecodebystro.presentation.dto.request.CambiarEstadoPedidoRequestDTO;
import com.ecodebystro.presentation.dto.request.ConfirmarPedidoRequestDTO;
import com.ecodebystro.presentation.dto.request.CrearPedidoRequestDTO;
import com.ecodebystro.presentation.dto.response.PedidoResponseDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Tests de integración para PedidoController.
 * Valida el flujo completo de un pedido según el rol de cada actor.
 */
class PedidoControllerTest extends BaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private PedidoService pedidoService;

    // ─── COMENSAL: Crear pedido ───────────────────────────────────────────────

    @Test
    @WithMockUser(username = "comensal@bystro.com", roles = "COMENSAL")
    void testComensalCreaPedido() throws Exception {
        CrearPedidoRequestDTO request = CrearPedidoRequestDTO.builder()
                .mesaId("MESA-5")
                .comensalId(1L)
                .build();

        PedidoResponseDTO response = PedidoResponseDTO.builder()
                .id(10L)
                .idMesa("MESA-5")
                .estado(OrderStatus.PENDING_PAYMENT)
                .total(0.0)
                .comensalId(1L)
                .build();

        when(pedidoService.crearPedido("MESA-5", 1L)).thenReturn(response);

        mockMvc.perform(post("/api/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.idMesa").value("MESA-5"))
                .andExpect(jsonPath("$.estado").value("PENDING_PAYMENT"));
    }

    @Test
    @WithMockUser(username = "comensal@bystro.com", roles = "COMENSAL")
    void testComensalConfirmaPedidoConCash() throws Exception {
        ConfirmarPedidoRequestDTO request = ConfirmarPedidoRequestDTO.builder()
                .metodo(MetodoPago.CASH)
                .build();

        PedidoResponseDTO response = PedidoResponseDTO.builder()
                .id(10L)
                .idMesa("MESA-5")
                .estado(OrderStatus.WAITING_CASHIER)
                .build();

        when(pedidoService.confirmarPedido(10L, MetodoPago.CASH)).thenReturn(response);

        mockMvc.perform(patch("/api/pedidos/10/confirmar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("WAITING_CASHIER"));
    }

    @Test
    @WithMockUser(username = "comensal@bystro.com", roles = "COMENSAL")
    void testComensalObtienePedidoPorId() throws Exception {
        PedidoResponseDTO response = PedidoResponseDTO.builder()
                .id(10L)
                .idMesa("MESA-5")
                .estado(OrderStatus.CONFIRMED)
                .total(25000.0)
                .build();

        when(pedidoService.obtenerPedidoPorId(10L)).thenReturn(response);

        mockMvc.perform(get("/api/pedidos/10")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.estado").value("CONFIRMED"));
    }

    // ─── COCINERO: Preparar pedido ────────────────────────────────────────────

    @Test
    @WithMockUser(username = "cocinero@bystro.com", roles = "COCINERO")
    void testCocineroPreparaPedido() throws Exception {
        CambiarEstadoPedidoRequestDTO request = CambiarEstadoPedidoRequestDTO.builder()
                .nuevoEstado(OrderStatus.PREPARING)
                .staffId(2L)
                .build();

        PedidoResponseDTO response = PedidoResponseDTO.builder()
                .id(10L)
                .idMesa("MESA-5")
                .estado(OrderStatus.PREPARING)
                .build();

        when(pedidoService.cambiarEstado(10L, OrderStatus.PREPARING, 2L)).thenReturn(response);

        mockMvc.perform(patch("/api/pedidos/10/estado")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("PREPARING"));
    }

    @Test
    @WithMockUser(username = "cocinero@bystro.com", roles = "COCINERO")
    void testCocineroMarcaPedidoListo() throws Exception {
        CambiarEstadoPedidoRequestDTO request = CambiarEstadoPedidoRequestDTO.builder()
                .nuevoEstado(OrderStatus.READY)
                .staffId(2L)
                .build();

        PedidoResponseDTO response = PedidoResponseDTO.builder()
                .id(10L)
                .idMesa("MESA-5")
                .estado(OrderStatus.READY)
                .build();

        when(pedidoService.cambiarEstado(10L, OrderStatus.READY, 2L)).thenReturn(response);

        mockMvc.perform(patch("/api/pedidos/10/estado")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("READY"));
    }

    // ─── MESERO: Entregar pedido ──────────────────────────────────────────────

    @Test
    @WithMockUser(username = "mesero@bystro.com", roles = "MESERO")
    void testMeseroEntregaPedido() throws Exception {
        CambiarEstadoPedidoRequestDTO request = CambiarEstadoPedidoRequestDTO.builder()
                .nuevoEstado(OrderStatus.DELIVERED)
                .staffId(3L)
                .build();

        PedidoResponseDTO response = PedidoResponseDTO.builder()
                .id(10L)
                .idMesa("MESA-5")
                .estado(OrderStatus.DELIVERED)
                .build();

        when(pedidoService.cambiarEstado(10L, OrderStatus.DELIVERED, 3L)).thenReturn(response);

        mockMvc.perform(patch("/api/pedidos/10/estado")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("DELIVERED"));
    }

    // ─── SIN AUTENTICACION: Acceso denegado ──────────────────────────────────

    @Test
    void testAccesoDenegadoSinAutenticacion() throws Exception {
        mockMvc.perform(get("/api/pedidos/10"))
                .andExpect(status().isUnauthorized());
    }
}
