package com.ecodebystro.presentation.controller;

import com.ecodebystro.application.service.AuthService;
import com.ecodebystro.domain.enums.Rol;
import com.ecodebystro.presentation.dto.request.LoginRequestDTO;
import com.ecodebystro.presentation.dto.request.RegisterRequestDTO;
import com.ecodebystro.presentation.dto.response.AuthResponseDTO;
import com.ecodebystro.presentation.dto.response.ErrorResponseDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlador de autenticacion: login y registro de usuarios.
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Autenticacion", description = "Endpoints de login y registro de usuarios")
public class AuthController {

    private final AuthService authService;

    /**
     * Inicia sesion de un usuario existente.
     *
     * @param request credenciales de acceso
     * @return JWT y datos basicos del usuario autenticado
     */
    @Operation(summary = "Iniciar sesion", description = "Autentica credenciales y retorna un token JWT")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Login exitoso",
                    content = @Content(schema = @Schema(implementation = AuthResponseDTO.class))),
            @ApiResponse(responseCode = "400", description = "Credenciales invalidas",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(responseCode = "401", description = "Autenticacion fallida",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @PostMapping("/login")
    public ResponseEntity<AuthResponseDTO> login(@Valid @RequestBody LoginRequestDTO request) {
        return ResponseEntity.ok(authService.login(request));
    }

    /**
     * Registra un usuario nuevo en el sistema.
     *
     * @param request datos de registro
     * @return JWT y datos basicos del usuario creado
     */
    @Operation(summary = "Registrar usuario", description = "Crea un nuevo usuario y retorna un token JWT")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Registro exitoso",
                    content = @Content(schema = @Schema(implementation = AuthResponseDTO.class))),
            @ApiResponse(responseCode = "400", description = "Datos de registro invalidos o email duplicado",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @PostMapping("/register")
    public ResponseEntity<AuthResponseDTO> registrar(@Valid @RequestBody RegisterRequestDTO request) {
        if (request.getRol() == null) {
            request.setRol(Rol.COMENSAL);
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.registrar(request));
    }
}
