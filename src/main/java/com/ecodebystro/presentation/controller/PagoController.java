package com.ecodebystro.presentation.controller;

import com.ecodebystro.application.service.PagoService;
import com.ecodebystro.domain.model.usuario.Usuario;
import com.ecodebystro.presentation.dto.request.IniciarPagoRequestDTO;
import com.ecodebystro.presentation.dto.response.ErrorResponseDTO;
import com.ecodebystro.presentation.dto.response.PagoResponseDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlador de pagos: iniciar, confirmar efectivo e historial.
 */
@RestController
@RequestMapping("/api/pagos")
@RequiredArgsConstructor
@SecurityRequirement(name = "BearerAuth")
@Tag(name = "Pagos", description = "Gestion de pagos: inicio, confirmacion y consulta")
public class PagoController {

    private final PagoService pagoService;

    /**
     * Inicia un proceso de pago para un pedido.
     *
     * @param request datos del pago (pedidoId, metodo)
     * @return pago registrado
     */
    @Operation(summary = "Iniciar pago",
            description = "Registra un pago para un pedido pendiente. Para pagos digitales se confirma automaticamente.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Pago iniciado exitosamente",
                    content = @Content(schema = @Schema(implementation = PagoResponseDTO.class))),
            @ApiResponse(responseCode = "400", description = "Datos invalidos",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(responseCode = "402", description = "Error en el procesamiento del pago",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(responseCode = "404", description = "Pedido no encontrado",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @PostMapping("/iniciar")
    public ResponseEntity<PagoResponseDTO> iniciarPago(@Valid @RequestBody IniciarPagoRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(pagoService.iniciarPago(request.getPedidoId(), request.getMetodo()));
    }

    /**
     * Confirma un pago en efectivo (solo cajeros).
     *
     * @param id identificador del pago
     * @param usuario cajero autenticado
     * @return pago confirmado
     */
    @Operation(summary = "Confirmar pago en efectivo",
            description = "Permite a un cajero confirmar la recepcion de un pago en efectivo")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Pago confirmado exitosamente",
                    content = @Content(schema = @Schema(implementation = PagoResponseDTO.class))),
            @ApiResponse(responseCode = "402", description = "Error en la confirmacion del pago",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(responseCode = "403", description = "Acceso denegado — solo cajeros",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(responseCode = "404", description = "Pago no encontrado",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @PreAuthorize("hasRole('CAJERO')")
    @PatchMapping("/{id}/confirmar-efectivo")
    public ResponseEntity<PagoResponseDTO> confirmarEfectivo(
            @Parameter(description = "ID del pago", example = "1")
            @PathVariable Long id,
            @AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(pagoService.confirmarEfectivo(id, usuario.getId()));
    }

    /**
     * Obtiene el historial de pagos del comensal autenticado.
     *
     * @param usuario comensal autenticado
     * @return lista de pagos realizados
     */
    @Operation(summary = "Historial de pagos",
            description = "Retorna el historial de pagos del comensal autenticado")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Historial obtenido exitosamente",
                    content = @Content(array = @ArraySchema(
                            schema = @Schema(implementation = PagoResponseDTO.class))))
    })
    @GetMapping("/historial")
    public ResponseEntity<List<PagoResponseDTO>> obtenerHistorial(
            @AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(pagoService.obtenerHistorial(usuario.getId()));
    }
}
