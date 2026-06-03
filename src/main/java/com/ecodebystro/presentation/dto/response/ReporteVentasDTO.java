package com.ecodebystro.presentation.dto.response;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReporteVentasDTO {

    private LocalDate fecha;
    private Double totalRecaudado;
    private Long cantidadPedidos;
    private List<TopProductoDTO> topProductos;
    private Map<Integer, Long> pedidosPorHora;
}
