package com.ecodebystro.application.service;

import com.ecodebystro.application.mapper.PagoMapper;
import com.ecodebystro.application.mapper.PedidoMapper;
import com.ecodebystro.domain.enums.MetodoPago;
import com.ecodebystro.domain.enums.OrderStatus;
import com.ecodebystro.domain.enums.Rol;
import com.ecodebystro.domain.exception.DominioException;
import com.ecodebystro.domain.exception.PaymentException;
import com.ecodebystro.domain.exception.ResourceNotFoundException;
import com.ecodebystro.domain.model.pago.Pago;
import com.ecodebystro.domain.model.pedido.Pedido;
import com.ecodebystro.domain.model.usuario.Cajero;
import com.ecodebystro.domain.model.usuario.Usuario;
import com.ecodebystro.domain.order.state.WaitingCashierState;
import com.ecodebystro.domain.payment.strategy.PaymentResult;
import com.ecodebystro.domain.payment.strategy.PaymentStrategy;
import com.ecodebystro.domain.repository.PagoRepository;
import com.ecodebystro.domain.repository.PedidoRepository;
import com.ecodebystro.domain.repository.UsuarioRepository;
import com.ecodebystro.presentation.dto.response.PagoResponseDTO;
import com.ecodebystro.presentation.dto.response.PedidoResponseDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Servicio de gestion de pagos: inicio, confirmacion en efectivo, digital e historial.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class PagoService {

    private final PagoRepository pagoRepository;
    private final PedidoRepository pedidoRepository;
    private final UsuarioRepository usuarioRepository;
    private final PagoMapper pagoMapper;
    private final PedidoMapper pedidoMapper;
    private final FidelizacionService fidelizacionService;
    private final NotificationBroker notificationBroker;
    private final Map<String, PaymentStrategy> paymentStrategies;

    /**
     * Inicia un pago para un pedido pendiente.
     *
     * @param pedidoId identificador del pedido
     * @param metodo metodo de pago seleccionado
     * @return pago registrado
     */
    public PagoResponseDTO iniciarPago(Long pedidoId, MetodoPago metodo) {
        Pedido pedido = pedidoRepository.findById(pedidoId)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido no encontrado con id: " + pedidoId));

        if (!OrderStatus.PENDING_PAYMENT.equals(pedido.getEstado()) 
                && !OrderStatus.WAITING_CASHIER.equals(pedido.getEstado())) {
            throw new PaymentException("El pedido no esta en un estado apto para pago");
        }

        // Selección de la estrategia adecuada
        String strategyKey = (MetodoPago.CASH.equals(metodo)) ? "cashPaymentStrategy" : "wompiDigitalStrategy";
        PaymentStrategy strategy = paymentStrategies.get(strategyKey);
        if (strategy == null) {
            throw new PaymentException("Estrategia de pago no configurada para: " + metodo);
        }

        // Si ya existe un pago pendiente/previo para este pedido, lo removemos
        Pago oldPago = pedido.getPago();
        if (oldPago != null) {
            pagoRepository.delete(oldPago);
            pedido.asignarPago(null);
            pagoRepository.flush();
        }

        // Crear registro de pago inicial (exitoso=false)
        Pago pago = Pago.builder()
                .pedido(pedido)
                .monto(pedido.getTotal())
                .metodo(metodo)
                .exitoso(false)
                .build();

        Pago guardado = pagoRepository.save(pago);
        pedido.asignarPago(guardado);
        pedidoRepository.saveAndFlush(pedido);

        // Procesar pago con la estrategia seleccionada
        Map<String, String> params = new HashMap<>();
        params.put("email", pedido.getComensal().getEmail());
        
        PaymentResult result = strategy.procesarPago(pedido.getId(), pedido.getTotal(), params);

        if (MetodoPago.CASH.equals(metodo) && "PENDING_CASHIER".equals(result.estado())) {
            pedido.transicionarEstado(new WaitingCashierState());
            Pedido pedidoActualizado = pedidoRepository.save(pedido);
            notificationBroker.notificarCajero(pedidoMapper.toResponseDTO(pedidoActualizado));
        }

        if (result.transaccionId() != null) {
            guardado.setTransaccionExternaId(result.transaccionId());
            pagoRepository.save(guardado);
        } else {
            guardado.setTransaccionExternaId(metodo.name() + "-" + pedido.getId());
            pagoRepository.save(guardado);
        }

        PagoResponseDTO response = pagoMapper.toResponseDTO(guardado);
        response.setUrlRedireccion(result.urlRedireccion());
        return response;
    }

    /**
     * Confirma un pago en efectivo por parte de un cajero.
     *
     * @param pagoId identificador del pago
     * @param cajeroId identificador del cajero
     * @return pago confirmado
     */
    public PagoResponseDTO confirmarEfectivo(Long pagoId, Long cajeroId) {
        Pago pago = pagoRepository.findById(pagoId)
                .orElseThrow(() -> new ResourceNotFoundException("Pago no encontrado con id: " + pagoId));
        if (!MetodoPago.CASH.equals(pago.getMetodo())) {
            throw new PaymentException("Solo se pueden confirmar pagos en efectivo");
        }
        if (Boolean.TRUE.equals(pago.getExitoso())) {
            throw new PaymentException("Este pago ya fue confirmado");
        }
        Usuario usuario = usuarioRepository.findById(cajeroId)
                .orElseThrow(() -> new DominioException("Cajero no encontrado"));
        if (!Rol.CAJERO.equals(usuario.getRol())) {
            throw new DominioException("Solo un cajero puede confirmar pagos en efectivo");
        }

        pago.setExitoso(true);
        pago.setCajero((Cajero) usuario);

        Pedido pedido = pago.getPedido();
        // Transicionar a CONFIRMED usando el State Pattern
        pedido.transicionarEstado(new com.ecodebystro.domain.order.state.ConfirmedState());
        pedidoRepository.save(pedido);

        fidelizacionService.acumularPuntos(pedido.getComensal().getId(), pedido.getTotal());
        notificationBroker.notificarCambioEstado(pedidoMapper.toResponseDTO(pedido));

        return pagoMapper.toResponseDTO(pagoRepository.save(pago));
    }

    /**
     * Confirma o rechaza un pago digital proveniente de webhook.
     *
     * @param transaccionExternaId ID de transaccion de Wompi
     * @param exitoso true si fue APPROVED, false en caso contrario
     */
    public void confirmarPagoDigital(String transaccionExternaId, boolean exitoso) {
        Pago pago = pagoRepository.findByTransaccionExternaId(transaccionExternaId)
                .orElseThrow(() -> new ResourceNotFoundException("Pago no encontrado con transaccion externa ID: " + transaccionExternaId));

        if (Boolean.TRUE.equals(pago.getExitoso())) {
            log.info("El pago con transaccion {} ya estaba confirmado", transaccionExternaId);
            return;
        }

        if (exitoso) {
            pago.setExitoso(true);
            pagoRepository.save(pago);

            Pedido pedido = pago.getPedido();
            pedido.transicionarEstado(new com.ecodebystro.domain.order.state.ConfirmedState());
            pedidoRepository.save(pedido);

            fidelizacionService.acumularPuntos(pedido.getComensal().getId(), pedido.getTotal());
            notificationBroker.notificarCambioEstado(pedidoMapper.toResponseDTO(pedido));
            log.info("Pago digital confirmado exitosamente para transaccion: {}", transaccionExternaId);
        } else {
            pago.setExitoso(false);
            pagoRepository.save(pago);
            log.warn("Pago digital declinado/rechazado para transaccion: {}", transaccionExternaId);
        }
    }

    /**
     * Obtiene historial de pagos de un comensal.
     *
     * @param comensalId identificador del comensal
     * @return lista de pagos del comensal
     */
    @Transactional(readOnly = true)
    public List<PagoResponseDTO> obtenerHistorial(Long comensalId) {
        return pedidoRepository.findByComensalIdAndEstado(comensalId, OrderStatus.DELIVERED).stream()
                .map(Pedido::getPago)
                .filter(pago -> pago != null)
                .map(pagoMapper::toResponseDTO)
                .toList();
    }
}
