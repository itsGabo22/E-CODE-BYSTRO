package com.ecodebystro.application.service;

import com.ecodebystro.application.mapper.PedidoMapper;
import com.ecodebystro.domain.enums.MetodoPago;
import com.ecodebystro.domain.enums.OrderStatus;
import com.ecodebystro.domain.enums.Rol;
import com.ecodebystro.domain.exception.DominioException;
import com.ecodebystro.domain.exception.ResourceNotFoundException;
import com.ecodebystro.domain.model.menu.Producto;
import com.ecodebystro.domain.model.pago.Pago;
import com.ecodebystro.domain.model.pedido.DetallePedido;
import com.ecodebystro.domain.model.pedido.Pedido;
import com.ecodebystro.domain.model.usuario.Comensal;
import com.ecodebystro.domain.model.usuario.Usuario;
import com.ecodebystro.domain.payment.strategy.PaymentStrategy;
import com.ecodebystro.domain.payment.strategy.PaymentResult;
import java.util.Map;
import com.ecodebystro.domain.repository.PagoRepository;
import com.ecodebystro.domain.repository.PedidoRepository;
import com.ecodebystro.domain.repository.ProductoRepository;
import com.ecodebystro.domain.repository.UsuarioRepository;
import com.ecodebystro.infrastructure.redis.CarritoCacheRepository;
import com.ecodebystro.presentation.dto.request.AgregarProductoRequestDTO;
import com.ecodebystro.presentation.dto.request.DetallePedidoDTO;
import com.ecodebystro.presentation.dto.response.PedidoResponseDTO;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class PedidoService {

    private final PedidoRepository pedidoRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;
    private final PagoRepository pagoRepository;
    private final CarritoCacheRepository carritoCacheRepository;
    private final PedidoMapper pedidoMapper;
    private final FidelizacionService fidelizacionService;
    private final NotificationBroker notificationBroker;

    /**
     * Crea pedido pendiente de pago desde el carrito temporal de Redis.
     *
     * @param mesaId identificador de mesa
     * @param comensalId identificador del comensal
     * @return pedido creado
     */
    public PedidoResponseDTO crearPedido(String mesaId, Long comensalId) {
        Comensal comensal = obtenerComensal(comensalId);
        Pedido pedido = Pedido.builder()
                .idMesa(mesaId)
                .comensal(comensal)
                .estado(OrderStatus.PENDING_PAYMENT)
                .esTemporalBoolean(false)
                .total(0.0)
                .build();
        carritoCacheRepository.obtenerCarrito(mesaId)
                .orElse(List.of())
                .forEach(item -> pedido.agregarDetalle(crearDetalleDesdeCache(item, pedido)));
        Pedido guardado = pedidoRepository.save(pedido);
        carritoCacheRepository.limpiarCarrito(mesaId);
        return pedidoMapper.toResponseDTO(guardado);
    }

    /**
     * Agrega producto a un pedido pendiente de pago.
     *
     * @param pedidoId identificador del pedido
     * @param dto datos del producto
     * @return pedido actualizado
     */
    public PedidoResponseDTO agregarProducto(Long pedidoId, AgregarProductoRequestDTO dto) {
        Pedido pedido = obtenerPedido(pedidoId);
        if (!OrderStatus.PENDING_PAYMENT.equals(pedido.getEstado())) {
            throw new DominioException("Solo se pueden modificar pedidos pendientes de pago");
        }
        Producto producto = obtenerProductoDisponible(dto.getProductoId());
        DetallePedido detalle = DetallePedido.builder()
                .pedido(pedido)
                .producto(producto)
                .cantidad(dto.getCantidad())
                .instruccionesEspeciales(dto.getInstruccionesEspeciales())
                .subtotal(producto.getPrecio() * dto.getCantidad())
                .build();
        pedido.agregarDetalle(detalle);
        return pedidoMapper.toResponseDTO(pedidoRepository.save(pedido));
    }

    /**
     * Confirma un pedido usando el State Pattern y registra el pago.
     *
     * @param pedidoId identificador del pedido
     * @param metodo metodo de pago
     * @return pedido confirmado
     */
    public PedidoResponseDTO confirmarPedido(Long pedidoId, MetodoPago metodo) {
        Pedido pedido = obtenerPedido(pedidoId);
        PaymentStrategy strategy = crearPaymentStrategy(metodo);
        pedido.getStateObject().procesar(pedido, strategy);
        
        boolean esEfectivo = MetodoPago.CASH.equals(metodo);
        
        Pago oldPago = pedido.getPago();
        if (oldPago != null) {
            pagoRepository.delete(oldPago);
            pedido.asignarPago(null);
            pagoRepository.flush();
        }

        Pago pago = Pago.builder()
                .pedido(pedido)
                .monto(pedido.getTotal())
                .metodo(metodo)
                .exitoso(!esEfectivo)
                .transaccionExternaId(metodo.name() + "-" + pedido.getId())
                .build();
        pedido.asignarPago(pago);
        pagoRepository.save(pago);
        
        if (!esEfectivo) {
            fidelizacionService.acumularPuntos(pedido.getComensal().getId(), pedido.getTotal());
        }
        
        PedidoResponseDTO response = pedidoMapper.toResponseDTO(pedidoRepository.save(pedido));
        notificationBroker.notificarCambioEstado(response);
        return response;
    }

    /**
     * Cambia estado validando rol del staff ejecutor.
     *
     * @param pedidoId identificador del pedido
     * @param nuevoEstado estado destino
     * @param staffId identificador del staff
     * @return pedido actualizado
     */
    public PedidoResponseDTO cambiarEstado(Long pedidoId, OrderStatus nuevoEstado, Long staffId) {
        Pedido pedido = obtenerPedido(pedidoId);
        Usuario staff = usuarioRepository.findById(staffId)
                .orElseThrow(() -> new DominioException("Staff no encontrado"));
        validarRolParaTransicion(staff.getRol(), pedido.getEstado(), nuevoEstado);
        if (OrderStatus.PREPARING.equals(nuevoEstado)) {
            pedido.getStateObject().preparar(pedido);
        } else if (OrderStatus.READY.equals(nuevoEstado) || OrderStatus.DELIVERED.equals(nuevoEstado)) {
            pedido.getStateObject().entregar(pedido);
        } else if (OrderStatus.CANCELLED.equals(nuevoEstado)) {
            pedido.getStateObject().cancelar(pedido);
        } else {
            throw new DominioException("Transicion de estado no soportada");
        }
        PedidoResponseDTO response = pedidoMapper.toResponseDTO(pedidoRepository.save(pedido));
        notificationBroker.notificarCambioEstado(response);
        return response;
    }

    /**
     * Obtiene pedidos por estado.
     *
     * @param estado estado consultado
     * @return pedidos encontrados
     */
    @Transactional(readOnly = true)
    public List<PedidoResponseDTO> obtenerPorEstado(OrderStatus estado) {
        return pedidoRepository.findByEstado(estado).stream()
                .map(pedidoMapper::toResponseDTO)
                .toList();
    }

    /**
     * Obtiene pedidos activos de una mesa.
     *
     * @param mesaId identificador de mesa
     * @return pedidos activos
     */
    @Transactional(readOnly = true)
    public List<PedidoResponseDTO> obtenerPorMesa(String mesaId) {
        return pedidoRepository.findPedidosActivosPorMesa(mesaId).stream()
                .map(pedidoMapper::toResponseDTO)
                .toList();
    }

    /**
     * Obtiene historial de pedidos entregados de un comensal.
     *
     * @param comensalId identificador de comensal
     * @return pedidos entregados
     */
    @Transactional(readOnly = true)
    public List<PedidoResponseDTO> obtenerHistorial(Long comensalId) {
        return pedidoRepository.findByComensalIdAndEstado(comensalId, OrderStatus.DELIVERED).stream()
                .map(pedidoMapper::toResponseDTO)
                .toList();
    }

    /**
     * Obtiene un pedido por su identificador.
     *
     * @param pedidoId identificador del pedido
     * @return pedido encontrado
     */
    @Transactional(readOnly = true)
    public PedidoResponseDTO obtenerPedidoPorId(Long pedidoId) {
        Pedido pedido = pedidoRepository.findById(pedidoId)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido no encontrado con id: " + pedidoId));
        return pedidoMapper.toResponseDTO(pedido);
    }

    /**
     * Quita un detalle de un pedido pendiente de pago.
     *
     * @param pedidoId identificador del pedido
     * @param detalleId identificador del detalle a remover
     * @return pedido actualizado
     */
    public PedidoResponseDTO quitarProducto(Long pedidoId, Long detalleId) {
        Pedido pedido = obtenerPedido(pedidoId);
        if (!OrderStatus.PENDING_PAYMENT.equals(pedido.getEstado())) {
            throw new DominioException("Solo se pueden modificar pedidos pendientes de pago");
        }
        DetallePedido detalle = pedido.getDetalles().stream()
                .filter(d -> d.getId().equals(detalleId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Detalle no encontrado con id: " + detalleId));
        pedido.removerDetalle(detalle);
        return pedidoMapper.toResponseDTO(pedidoRepository.save(pedido));
    }

    private DetallePedido crearDetalleDesdeCache(DetallePedidoDTO item, Pedido pedido) {
        Producto producto = obtenerProductoDisponible(item.getProductoId());
        return DetallePedido.builder()
                .pedido(pedido)
                .producto(producto)
                .cantidad(item.getCantidad())
                .instruccionesEspeciales(item.getInstruccionesEspeciales())
                .subtotal(producto.getPrecio() * item.getCantidad())
                .build();
    }

    private Pedido obtenerPedido(Long pedidoId) {
        return pedidoRepository.findById(pedidoId)
                .orElseThrow(() -> new DominioException("Pedido no encontrado"));
    }

    private Comensal obtenerComensal(Long comensalId) {
        return usuarioRepository.findById(comensalId)
                .filter(Comensal.class::isInstance)
                .map(Comensal.class::cast)
                .orElseThrow(() -> new DominioException("Comensal no encontrado"));
    }

    private Producto obtenerProductoDisponible(Long productoId) {
        Producto producto = productoRepository.findById(productoId)
                .orElseThrow(() -> new DominioException("Producto no encontrado"));
        if (!producto.esDisponible()) {
            throw new DominioException("Producto agotado o no disponible");
        }
        return producto;
    }

    private PaymentStrategy crearPaymentStrategy(MetodoPago metodo) {
        return new PaymentStrategy() {
            @Override
            public PaymentResult procesarPago(Long pedidoId, Double monto, Map<String, String> params) {
                boolean esEfectivo = MetodoPago.CASH.equals(metodo);
                return new PaymentResult(!esEfectivo, metodo.name() + "-" + pedidoId, esEfectivo ? "PENDING_CASHIER" : "APPROVED", null, null);
            }

            @Override
            public String getNombre() {
                return metodo.name();
            }
        };
    }

    private void validarRolParaTransicion(Rol rol, OrderStatus estadoActual, OrderStatus nuevoEstado) {
        boolean cocineroValido = Rol.COCINERO.equals(rol)
                && ((OrderStatus.CONFIRMED.equals(estadoActual) && OrderStatus.PREPARING.equals(nuevoEstado))
                || (OrderStatus.PREPARING.equals(estadoActual) && OrderStatus.READY.equals(nuevoEstado)));
        boolean meseroValido = Rol.MESERO.equals(rol)
                && OrderStatus.READY.equals(estadoActual)
                && OrderStatus.DELIVERED.equals(nuevoEstado);
        boolean adminCancela = Rol.ADMIN.equals(rol) && OrderStatus.CANCELLED.equals(nuevoEstado);
        if (!cocineroValido && !meseroValido && !adminCancela) {
            throw new DominioException("Rol no autorizado para la transicion solicitada");
        }
    }
}
