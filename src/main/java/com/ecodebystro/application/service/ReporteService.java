package com.ecodebystro.application.service;

import com.ecodebystro.domain.enums.OrderStatus;
import com.ecodebystro.domain.repository.DetallePedidoRepository;
import com.ecodebystro.domain.repository.PagoRepository;
import com.ecodebystro.domain.repository.PedidoRepository;
import com.ecodebystro.presentation.dto.response.ActividadResponseDTO;
import com.ecodebystro.presentation.dto.response.ReporteVentasDTO;
import com.ecodebystro.presentation.dto.response.TopProductoDTO;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReporteService {

    private final PagoRepository pagoRepository;
    private final PedidoRepository pedidoRepository;
    private final DetallePedidoRepository detallePedidoRepository;

    /**
     * Genera reporte diario de ventas.
     *
     * @param fecha fecha consultada
     * @return reporte consolidado
     */
    public ReporteVentasDTO generarReporteDiario(LocalDate fecha) {
        List<TopProductoDTO> topProductos = detallePedidoRepository.findTopProductosByFecha(fecha, PageRequest.of(0, 3))
                .stream()
                .map(item -> TopProductoDTO.builder()
                        .nombre(item.getNombre())
                        .cantidadVendida(item.getCantidadVendida())
                        .build())
                .toList();
        Map<Integer, Long> pedidosPorHora = pedidoRepository.countPedidosPorHora(fecha).stream()
                .collect(Collectors.toMap(
                        PedidoRepository.PedidosPorHoraProjection::getHora,
                        PedidoRepository.PedidosPorHoraProjection::getCantidad
                ));
        return ReporteVentasDTO.builder()
                .fecha(fecha)
                .totalRecaudado(pagoRepository.sumPagosExitososByFecha(fecha))
                .cantidadPedidos(pedidoRepository.countByFecha(fecha))
                .topProductos(topProductos)
                .pedidosPorHora(pedidosPorHora)
                .build();
    }

    /**
     * Obtiene actividad operacional actual por estado.
     *
     * @return estadisticas en tiempo real
     */
    public ActividadResponseDTO obtenerActividad() {
        List<OrderStatus> activos = Arrays.asList(
                OrderStatus.PENDING_PAYMENT,
                OrderStatus.CONFIRMED,
                OrderStatus.PREPARING,
                OrderStatus.READY
        );
        Map<OrderStatus, Long> conteos = new EnumMap<>(OrderStatus.class);
        activos.forEach(estado -> conteos.put(estado, 0L));
        pedidoRepository.countByEstados(activos)
                .forEach(item -> conteos.put(item.getEstado(), item.getCantidad()));
        return ActividadResponseDTO.builder()
                .pedidosActivosPorEstado(conteos)
                .build();
    }
}
