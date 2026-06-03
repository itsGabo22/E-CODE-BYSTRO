package com.ecodebystro.presentation.controller;

import com.ecodebystro.application.service.NotificacionService;
import com.ecodebystro.domain.model.usuario.Usuario;
import com.ecodebystro.presentation.dto.request.SolicitarAsistenciaRequestDTO;
import com.ecodebystro.presentation.dto.response.ErrorResponseDTO;
import com.ecodebystro.presentation.dto.response.NotificacionResponseDTO;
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
 * Controlador de notificaciones de mesa: solicitar asistencia, consultar y atender.
 */
@RestController
@RequestMapping("/api/notificaciones")
@RequiredArgsConstructor
@SecurityRequirement(name = "BearerAuth")
@Tag(name = "Notificaciones", description = "Solicitudes de asistencia de mesa y atencion por meseros")
public class NotificacionController {

    private final NotificacionService notificacionService;

    /**
     * Solicita asistencia de mesa (servilletas, limpieza, llamar mesero).
     * Sujeto a cooldown de 2 minutos por mesa.
     *
     * @param request datos de la solicitud
     * @return notificacion creada
     */
    @Operation(summary = "Solicitar asistencia de mesa",
            description = "Crea una solicitud de asistencia desde una mesa. Sujeto a cooldown de 2 minutos.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Solicitud creada exitosamente",
                    content = @Content(schema = @Schema(implementation = NotificacionResponseDTO.class))),
            @ApiResponse(responseCode = "400", description = "Datos invalidos",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(responseCode = "429", description = "Cooldown activo — debe esperar antes de solicitar nuevamente",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @PostMapping("/mesa")
    public ResponseEntity<NotificacionResponseDTO> solicitarAsistencia(
            @Valid @RequestBody SolicitarAsistenciaRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(notificacionService.solicitarAsistencia(
                        request.getMesaId(), request.getTipo(), request.getComensalId()));
    }

    /**
     * Obtiene las notificaciones pendientes de atencion.
     *
     * @return lista de notificaciones no atendidas
     */
    @Operation(summary = "Notificaciones pendientes",
            description = "Lista las solicitudes de asistencia que aun no han sido atendidas (para meseros)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Notificaciones obtenidas",
                    content = @Content(array = @ArraySchema(
                            schema = @Schema(implementation = NotificacionResponseDTO.class))))
    })
    @PreAuthorize("hasRole('MESERO') or hasRole('ADMIN')")
    @GetMapping("/pendientes")
    public ResponseEntity<List<NotificacionResponseDTO>> obtenerPendientes() {
        return ResponseEntity.ok(notificacionService.obtenerPendientes());
    }

    /**
     * Marca una notificacion como atendida por el mesero autenticado.
     *
     * @param id identificador de la notificacion
     * @param usuario mesero autenticado
     * @return notificacion actualizada
     */
    @Operation(summary = "Marcar notificacion como atendida",
            description = "El mesero autenticado marca una solicitud de asistencia como atendida")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Notificacion atendida",
                    content = @Content(schema = @Schema(implementation = NotificacionResponseDTO.class))),
            @ApiResponse(responseCode = "400", description = "Solo meseros pueden atender",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(responseCode = "404", description = "Notificacion no encontrada",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @PreAuthorize("hasRole('MESERO')")
    @PatchMapping("/{id}/atender")
    public ResponseEntity<NotificacionResponseDTO> atenderNotificacion(
            @Parameter(description = "ID de la notificacion", example = "1")
            @PathVariable Long id,
            @AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(notificacionService.marcarAtendida(id, usuario.getId()));
    }
}
