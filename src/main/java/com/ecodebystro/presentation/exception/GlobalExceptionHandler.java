package com.ecodebystro.presentation.exception;

import com.ecodebystro.domain.exception.CooldownException;
import com.ecodebystro.domain.exception.DominioException;
import com.ecodebystro.domain.exception.PaymentException;
import com.ecodebystro.domain.exception.ResourceNotFoundException;
import com.ecodebystro.domain.exception.UnauthorizedStateTransitionException;
import com.ecodebystro.presentation.dto.response.ErrorResponseDTO;
import jakarta.servlet.http.HttpServletRequest;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Manejo centralizado de excepciones para toda la API REST.
 * Traduce excepciones de dominio e infraestructura a respuestas HTTP estandarizadas.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Recurso no encontrado → 404 Not Found.
     *
     * @param ex excepcion de recurso no encontrado
     * @param request solicitud HTTP original
     * @return respuesta con detalle del error
     */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponseDTO> handleResourceNotFound(
            ResourceNotFoundException ex, HttpServletRequest request) {
        return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage(), request);
    }

    /**
     * Transicion de estado no autorizada → 409 Conflict.
     *
     * @param ex excepcion de transicion invalida
     * @param request solicitud HTTP original
     * @return respuesta con detalle del conflicto
     */
    @ExceptionHandler(UnauthorizedStateTransitionException.class)
    public ResponseEntity<ErrorResponseDTO> handleUnauthorizedTransition(
            UnauthorizedStateTransitionException ex, HttpServletRequest request) {
        return buildResponse(HttpStatus.CONFLICT, ex.getMessage(), request);
    }

    /**
     * Cooldown activo en mesa → 429 Too Many Requests.
     *
     * @param ex excepcion de cooldown
     * @param request solicitud HTTP original
     * @return respuesta con detalle del rate limiting
     */
    @ExceptionHandler(CooldownException.class)
    public ResponseEntity<ErrorResponseDTO> handleCooldown(
            CooldownException ex, HttpServletRequest request) {
        return buildResponse(HttpStatus.TOO_MANY_REQUESTS, ex.getMessage(), request);
    }

    /**
     * Error de pago → 402 Payment Required.
     *
     * @param ex excepcion de pago
     * @param request solicitud HTTP original
     * @return respuesta con detalle del error de pago
     */
    @ExceptionHandler(PaymentException.class)
    public ResponseEntity<ErrorResponseDTO> handlePayment(
            PaymentException ex, HttpServletRequest request) {
        return buildResponse(HttpStatus.PAYMENT_REQUIRED, ex.getMessage(), request);
    }

    /**
     * Error de validacion de campos → 400 Bad Request con lista detallada.
     *
     * @param ex excepcion de validacion de Spring
     * @param request solicitud HTTP original
     * @return respuesta con lista de errores de validacion
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponseDTO> handleValidation(
            MethodArgumentNotValidException ex, HttpServletRequest request) {
        List<String> errors = ex.getBindingResult().getFieldErrors().stream()
                .map(fieldError -> fieldError.getField() + ": " + fieldError.getDefaultMessage())
                .toList();
        ErrorResponseDTO body = ErrorResponseDTO.builder()
                .timestamp(OffsetDateTime.now())
                .status(HttpStatus.BAD_REQUEST.value())
                .error(HttpStatus.BAD_REQUEST.getReasonPhrase())
                .message("Error de validacion en los campos enviados")
                .path(request.getRequestURI())
                .validationErrors(errors)
                .build();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    /**
     * Credenciales invalidas en login -> 401 Unauthorized.
     *
     * @param ex excepcion de autenticacion de Spring Security
     * @param request solicitud HTTP original
     * @return respuesta con mensaje controlado
     */
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorResponseDTO> handleBadCredentials(
            BadCredentialsException ex, HttpServletRequest request) {
        return buildResponse(HttpStatus.UNAUTHORIZED,
                "Credenciales invalidas: email o contrasena incorrectos", request);
    }

    /**
     * JSON invalido o valores no parseables -> 400 Bad Request.
     *
     * @param ex excepcion de lectura del cuerpo HTTP
     * @param request solicitud HTTP original
     * @return respuesta con mensaje controlado
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponseDTO> handleMessageNotReadable(
            HttpMessageNotReadableException ex, HttpServletRequest request) {
        return buildResponse(HttpStatus.BAD_REQUEST,
                "Solicitud invalida: verifica el JSON y los valores enviados", request);
    }

    /**
     * Acceso denegado por rol insuficiente → 403 Forbidden.
     *
     * @param ex excepcion de acceso denegado de Spring Security
     * @param request solicitud HTTP original
     * @return respuesta con detalle de acceso denegado
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponseDTO> handleAccessDenied(
            AccessDeniedException ex, HttpServletRequest request) {
        return buildResponse(HttpStatus.FORBIDDEN, "Acceso denegado: permisos insuficientes", request);
    }

    /**
     * Excepcion de dominio generica → 400 Bad Request.
     *
     * @param ex excepcion de dominio
     * @param request solicitud HTTP original
     * @return respuesta con detalle del error de dominio
     */
    @ExceptionHandler(DominioException.class)
    public ResponseEntity<ErrorResponseDTO> handleDominio(
            DominioException ex, HttpServletRequest request) {
        return buildResponse(HttpStatus.BAD_REQUEST, ex.getMessage(), request);
    }

    /**
     * Datos requeridos ausentes que causan referencias nulas -> 400 Bad Request.
     *
     * @param ex excepcion por dato nulo inesperado
     * @param request solicitud HTTP original
     * @return respuesta con mensaje controlado
     */
    @ExceptionHandler(NullPointerException.class)
    public ResponseEntity<ErrorResponseDTO> handleNullPointer(
            NullPointerException ex, HttpServletRequest request) {
        log.warn("Dato faltante o nulo en {}: {}", request.getRequestURI(), ex.getMessage());
        return buildResponse(HttpStatus.BAD_REQUEST,
                "Datos faltantes o invalidos en la solicitud", request);
    }

    /**
     * Excepcion generica (catch-all) → 500 Internal Server Error.
     *
     * @param ex excepcion no controlada
     * @param request solicitud HTTP original
     * @return respuesta generica de error interno
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponseDTO> handleGeneric(
            Exception ex, HttpServletRequest request) {
        log.error("Error no controlado en {}: {}", request.getRequestURI(), ex.getMessage(), ex);
        return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR,
                "Error interno del servidor", request);
    }

    /**
     * Construye una respuesta de error estandarizada.
     *
     * @param status codigo HTTP
     * @param message mensaje descriptivo
     * @param request solicitud original para obtener el path
     * @return respuesta HTTP con el cuerpo de error
     */
    private ResponseEntity<ErrorResponseDTO> buildResponse(
            HttpStatus status, String message, HttpServletRequest request) {
        ErrorResponseDTO body = ErrorResponseDTO.builder()
                .timestamp(OffsetDateTime.now())
                .status(status.value())
                .error(status.getReasonPhrase())
                .message(message)
                .path(request.getRequestURI())
                .build();
        return ResponseEntity.status(status).body(body);
    }
}
