package com.ecodebystro.presentation.controller;

import com.ecodebystro.application.service.FidelizacionService;
import com.ecodebystro.domain.model.usuario.Usuario;
import com.ecodebystro.presentation.dto.response.ErrorResponseDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlador de fidelizacion: consulta de puntos de loyalty.
 */
@RestController
@RequestMapping("/api/fidelizacion")
@RequiredArgsConstructor
@SecurityRequirement(name = "BearerAuth")
@Tag(name = "Fidelizacion", description = "Programa de puntos de lealtad para comensales")
public class FidelizacionController {

    private final FidelizacionService fidelizacionService;

    /**
     * Consulta los puntos del comensal autenticado.
     *
     * @param usuario comensal autenticado
     * @return puntos actuales de loyalty
     */
    @Operation(summary = "Consultar mis puntos",
            description = "Retorna los puntos de lealtad del comensal autenticado")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Puntos obtenidos exitosamente"),
            @ApiResponse(responseCode = "400", description = "El usuario no es un comensal",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @GetMapping("/puntos")
    public ResponseEntity<Map<String, Object>> obtenerMisPuntos(
            @AuthenticationPrincipal Usuario usuario) {
        Integer puntos = fidelizacionService.obtenerPuntos(usuario.getId());
        return ResponseEntity.ok(Map.of(
                "comensalId", usuario.getId(),
                "puntos", puntos
        ));
    }

    /**
     * Consulta puntos de un comensal especifico (solo admin).
     *
     * @param comensalId identificador del comensal
     * @return puntos del comensal consultado
     */
    @Operation(summary = "Consultar puntos de un comensal",
            description = "Permite a un administrador consultar los puntos de cualquier comensal")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Puntos obtenidos exitosamente"),
            @ApiResponse(responseCode = "400", description = "Comensal no encontrado",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(responseCode = "403", description = "Acceso denegado — solo administradores",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/puntos/{comensalId}")
    public ResponseEntity<Map<String, Object>> obtenerPuntosDeOtroComensal(
            @Parameter(description = "ID del comensal", example = "5")
            @PathVariable Long comensalId) {
        Integer puntos = fidelizacionService.obtenerPuntos(comensalId);
        return ResponseEntity.ok(Map.of(
                "comensalId", comensalId,
                "puntos", puntos
        ));
    }
}
