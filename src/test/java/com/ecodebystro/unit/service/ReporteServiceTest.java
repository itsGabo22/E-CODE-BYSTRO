package com.ecodebystro.unit.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.ecodebystro.application.service.ReporteService;
import com.ecodebystro.domain.enums.OrderStatus;
import com.ecodebystro.domain.repository.DetallePedidoRepository;
import com.ecodebystro.domain.repository.PagoRepository;
import com.ecodebystro.domain.repository.PedidoRepository;
import com.ecodebystro.presentation.dto.response.ActividadResponseDTO;
import com.ecodebystro.presentation.dto.response.ReporteVentasDTO;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class ReporteServiceTest {

    @Mock
    private PagoRepository pagoRepository;

    @Mock
    private PedidoRepository pedidoRepository;

    @Mock
    private DetallePedidoRepository detallePedidoRepository;

    @InjectMocks
    private ReporteService reporteService;

    @Test
    void testGenerarReporteDiario() {
        LocalDate date = LocalDate.of(2026, 6, 2);

        DetallePedidoRepository.TopProductoProjection topProd = mock(DetallePedidoRepository.TopProductoProjection.class);
        when(topProd.getNombre()).thenReturn("Tacos");
        when(topProd.getCantidadVendida()).thenReturn(15L);
        when(detallePedidoRepository.findTopProductosByFecha(eq(date), any(Pageable.class))).thenReturn(List.of(topProd));

        PedidoRepository.PedidosPorHoraProjection horaProj = mock(PedidoRepository.PedidosPorHoraProjection.class);
        when(horaProj.getHora()).thenReturn(12);
        when(horaProj.getCantidad()).thenReturn(5L);
        when(pedidoRepository.countPedidosPorHora(date)).thenReturn(List.of(horaProj));

        when(pagoRepository.sumPagosExitososByFecha(date)).thenReturn(150000.0);
        when(pedidoRepository.countByFecha(date)).thenReturn(20L);

        ReporteVentasDTO dto = reporteService.generarReporteDiario(date);

        assertNotNull(dto);
        assertEquals(date, dto.getFecha());
        assertEquals(150000.0, dto.getTotalRecaudado());
        assertEquals(20L, dto.getCantidadPedidos());
        assertEquals(1, dto.getTopProductos().size());
        assertEquals("Tacos", dto.getTopProductos().get(0).getNombre());
        assertEquals(15L, dto.getTopProductos().get(0).getCantidadVendida());
        assertTrue(dto.getPedidosPorHora().containsKey(12));
        assertEquals(5L, dto.getPedidosPorHora().get(12));
    }

    @Test
    void testObtenerActividad() {
        PedidoRepository.EstadoPedidoProjection estProj = mock(PedidoRepository.EstadoPedidoProjection.class);
        when(estProj.getEstado()).thenReturn(OrderStatus.PREPARING);
        when(estProj.getCantidad()).thenReturn(3L);

        when(pedidoRepository.countByEstados(any())).thenReturn(List.of(estProj));

        ActividadResponseDTO dto = reporteService.obtenerActividad();

        assertNotNull(dto);
        assertEquals(3L, dto.getPedidosActivosPorEstado().get(OrderStatus.PREPARING));
        assertEquals(0L, dto.getPedidosActivosPorEstado().get(OrderStatus.READY));
    }
}
