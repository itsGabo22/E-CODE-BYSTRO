package com.ecodebystro.presentation.controller;

import com.ecodebystro.application.service.ReporteService;
import com.ecodebystro.domain.repository.DetallePedidoRepository;
import com.ecodebystro.presentation.dto.response.ActividadResponseDTO;
import com.ecodebystro.presentation.dto.response.ErrorResponseDTO;
import com.ecodebystro.presentation.dto.response.ReporteVentasDTO;
import com.ecodebystro.presentation.dto.response.TopProductoDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlador de reportes — solo accesible por administradores.
 */
@RestController
@RequestMapping("/api/reportes")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@SecurityRequirement(name = "BearerAuth")
@Tag(name = "Reportes", description = "Reportes y estadisticas operacionales — solo administradores")
public class ReporteController {

    private final ReporteService reporteService;
    private final DetallePedidoRepository detallePedidoRepository;

    /**
     * Genera reporte diario de ventas para una fecha dada.
     *
     * @param fecha fecha del reporte en formato yyyy-MM-dd
     * @return reporte consolidado con total recaudado, pedidos y top productos
     */
    @Operation(summary = "Reporte diario de ventas",
            description = "Genera reporte consolidado de ventas para una fecha especifica")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Reporte generado exitosamente",
                    content = @Content(schema = @Schema(implementation = ReporteVentasDTO.class))),
            @ApiResponse(responseCode = "403", description = "Acceso denegado — solo administradores",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @GetMapping("/ventas")
    public ResponseEntity<ReporteVentasDTO> obtenerReporteVentas(
            @Parameter(description = "Fecha del reporte", example = "2026-06-02")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return ResponseEntity.ok(reporteService.generarReporteDiario(fecha));
    }

    /**
     * Obtiene actividad operacional en tiempo real.
     *
     * @return estadisticas de pedidos por estado
     */
    @Operation(summary = "Actividad en tiempo real",
            description = "Muestra la cantidad de pedidos activos agrupados por estado")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Actividad obtenida exitosamente",
                    content = @Content(schema = @Schema(implementation = ActividadResponseDTO.class))),
            @ApiResponse(responseCode = "403", description = "Acceso denegado",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @GetMapping("/actividad")
    public ResponseEntity<ActividadResponseDTO> obtenerActividad() {
        return ResponseEntity.ok(reporteService.obtenerActividad());
    }

    /**
     * Obtiene los productos mas vendidos del dia actual.
     *
     * @return top 5 productos por cantidad vendida
     */
    @Operation(summary = "Top productos del dia",
            description = "Lista los productos mas vendidos del dia actual")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Top productos obtenidos",
                    content = @Content(array = @ArraySchema(
                            schema = @Schema(implementation = TopProductoDTO.class)))),
            @ApiResponse(responseCode = "403", description = "Acceso denegado",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @GetMapping("/productos/top")
    public ResponseEntity<List<TopProductoDTO>> obtenerTopProductos() {
        List<TopProductoDTO> top = detallePedidoRepository
                .findTopProductosByFecha(LocalDate.now(), PageRequest.of(0, 5))
                .stream()
                .map(item -> TopProductoDTO.builder()
                        .nombre(item.getNombre())
                        .cantidadVendida(item.getCantidadVendida())
                        .build())
                .toList();
        return ResponseEntity.ok(top);
    }
}
