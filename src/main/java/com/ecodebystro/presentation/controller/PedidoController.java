package com.ecodebystro.presentation.controller;

import com.ecodebystro.application.service.PedidoService;
import com.ecodebystro.domain.enums.OrderStatus;
import com.ecodebystro.presentation.dto.request.AgregarProductoRequestDTO;
import com.ecodebystro.presentation.dto.request.CambiarEstadoPedidoRequestDTO;
import com.ecodebystro.presentation.dto.request.ConfirmarPedidoRequestDTO;
import com.ecodebystro.presentation.dto.request.CrearPedidoRequestDTO;
import com.ecodebystro.presentation.dto.response.ErrorResponseDTO;
import com.ecodebystro.presentation.dto.response.PedidoResponseDTO;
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
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlador de gestion de pedidos.
 * Requiere autenticacion JWT para todos los endpoints.
 */
@RestController
@RequestMapping("/api/pedidos")
@RequiredArgsConstructor
@SecurityRequirement(name = "BearerAuth")
@Tag(name = "Pedidos", description = "Gestion del ciclo de vida de pedidos")
public class PedidoController {

    private final PedidoService pedidoService;

    /**
     * Crea un nuevo pedido desde el carrito temporal de Redis.
     *
     * @param request datos para crear el pedido (mesaId, comensalId)
     * @return pedido creado
     */
    @Operation(summary = "Crear pedido", description = "Crea un pedido desde el carrito temporal de la mesa")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Pedido creado exitosamente",
                    content = @Content(schema = @Schema(implementation = PedidoResponseDTO.class))),
            @ApiResponse(responseCode = "400", description = "Datos invalidos o comensal no encontrado",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @PostMapping
    public ResponseEntity<PedidoResponseDTO> crearPedido(@Valid @RequestBody CrearPedidoRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(pedidoService.crearPedido(request.getMesaId(), request.getComensalId()));
    }

    /**
     * Obtiene el detalle de un pedido por su identificador.
     *
     * @param id identificador del pedido
     * @return detalle completo del pedido
     */
    @Operation(summary = "Obtener pedido por ID", description = "Retorna el detalle completo de un pedido")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Pedido encontrado",
                    content = @Content(schema = @Schema(implementation = PedidoResponseDTO.class))),
            @ApiResponse(responseCode = "404", description = "Pedido no encontrado",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @GetMapping("/{id}")
    public ResponseEntity<PedidoResponseDTO> obtenerPedido(
            @Parameter(description = "ID del pedido", example = "1")
            @PathVariable Long id) {
        return ResponseEntity.ok(pedidoService.obtenerPedidoPorId(id));
    }

    /**
     * Agrega un producto a un pedido pendiente de pago.
     *
     * @param id identificador del pedido
     * @param request datos del producto a agregar
     * @return pedido actualizado
     */
    @Operation(summary = "Agregar producto al pedido",
            description = "Agrega un producto a un pedido en estado PENDING_PAYMENT")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto agregado exitosamente",
                    content = @Content(schema = @Schema(implementation = PedidoResponseDTO.class))),
            @ApiResponse(responseCode = "400", description = "Pedido no modificable o producto no disponible",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @PostMapping("/{id}/productos")
    public ResponseEntity<PedidoResponseDTO> agregarProducto(
            @Parameter(description = "ID del pedido", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody AgregarProductoRequestDTO request) {
        return ResponseEntity.ok(pedidoService.agregarProducto(id, request));
    }

    /**
     * Quita un producto de un pedido pendiente de pago.
     *
     * @param id identificador del pedido
     * @param detalleId identificador del detalle a remover
     * @return pedido actualizado
     */
    @Operation(summary = "Quitar producto del pedido",
            description = "Remueve un producto de un pedido en estado PENDING_PAYMENT")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto removido exitosamente",
                    content = @Content(schema = @Schema(implementation = PedidoResponseDTO.class))),
            @ApiResponse(responseCode = "400", description = "Pedido no modificable",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(responseCode = "404", description = "Detalle no encontrado",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @DeleteMapping("/{id}/productos/{detalleId}")
    public ResponseEntity<PedidoResponseDTO> quitarProducto(
            @Parameter(description = "ID del pedido", example = "1")
            @PathVariable Long id,
            @Parameter(description = "ID del detalle", example = "5")
            @PathVariable Long detalleId) {
        return ResponseEntity.ok(pedidoService.quitarProducto(id, detalleId));
    }

    /**
     * Confirma un pedido con el metodo de pago seleccionado.
     *
     * @param id identificador del pedido
     * @param request metodo de pago elegido
     * @return pedido confirmado
     */
    @Operation(summary = "Confirmar pedido",
            description = "Confirma un pedido pendiente aplicando el metodo de pago seleccionado")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Pedido confirmado exitosamente",
                    content = @Content(schema = @Schema(implementation = PedidoResponseDTO.class))),
            @ApiResponse(responseCode = "400", description = "Estado invalido para confirmacion",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(responseCode = "402", description = "Error en el procesamiento del pago",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @PatchMapping("/{id}/confirmar")
    public ResponseEntity<PedidoResponseDTO> confirmarPedido(
            @Parameter(description = "ID del pedido", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody ConfirmarPedidoRequestDTO request) {
        return ResponseEntity.ok(pedidoService.confirmarPedido(id, request.getMetodo()));
    }

    /**
     * Cambia el estado de un pedido segun las reglas de negocio del actor.
     *
     * @param id identificador del pedido
     * @param request nuevo estado y staff ejecutor
     * @return pedido con estado actualizado
     */
    @Operation(summary = "Cambiar estado del pedido",
            description = "Transiciona el estado del pedido validando el rol del staff (COCINERO, MESERO, ADMIN)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Estado cambiado exitosamente",
                    content = @Content(schema = @Schema(implementation = PedidoResponseDTO.class))),
            @ApiResponse(responseCode = "400", description = "Transicion no permitida",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(responseCode = "409", description = "Conflicto de estado",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @PatchMapping("/{id}/estado")
    public ResponseEntity<PedidoResponseDTO> cambiarEstado(
            @Parameter(description = "ID del pedido", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody CambiarEstadoPedidoRequestDTO request) {
        return ResponseEntity.ok(pedidoService.cambiarEstado(id, request.getNuevoEstado(), request.getStaffId()));
    }

    /**
     * Obtiene pedidos filtrados por estado.
     *
     * @param status estado a consultar
     * @return pedidos en el estado solicitado
     */
    @Operation(summary = "Pedidos por estado",
            description = "Lista todos los pedidos que se encuentran en un estado especifico (para staff)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Pedidos obtenidos exitosamente",
                    content = @Content(array = @ArraySchema(
                            schema = @Schema(implementation = PedidoResponseDTO.class))))
    })
    @GetMapping("/estado/{status}")
    public ResponseEntity<List<PedidoResponseDTO>> obtenerPorEstado(
            @Parameter(description = "Estado del pedido", example = "PREPARING")
            @PathVariable OrderStatus status) {
        return ResponseEntity.ok(pedidoService.obtenerPorEstado(status));
    }

    /**
     * Obtiene los pedidos activos de una mesa especifica.
     *
     * @param mesaId identificador de la mesa
     * @return pedidos activos de la mesa
     */
    @Operation(summary = "Pedidos activos de una mesa",
            description = "Lista los pedidos activos asociados a una mesa")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Pedidos de mesa obtenidos",
                    content = @Content(array = @ArraySchema(
                            schema = @Schema(implementation = PedidoResponseDTO.class))))
    })
    @GetMapping("/mesa/{mesaId}")
    public ResponseEntity<List<PedidoResponseDTO>> obtenerPorMesa(
            @Parameter(description = "ID de la mesa", example = "mesa-01")
            @PathVariable String mesaId) {
        return ResponseEntity.ok(pedidoService.obtenerPorMesa(mesaId));
    }
}
