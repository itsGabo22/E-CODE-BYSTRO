package com.ecodebystro.unit.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.ecodebystro.application.mapper.PagoMapper;
import com.ecodebystro.application.mapper.PedidoMapper;
import com.ecodebystro.application.service.FidelizacionService;
import com.ecodebystro.application.service.NotificationBroker;
import com.ecodebystro.application.service.PagoService;
import com.ecodebystro.domain.enums.MetodoPago;
import com.ecodebystro.domain.enums.OrderStatus;
import com.ecodebystro.domain.enums.Rol;
import com.ecodebystro.domain.exception.DominioException;
import com.ecodebystro.domain.exception.PaymentException;
import com.ecodebystro.domain.exception.ResourceNotFoundException;
import com.ecodebystro.domain.model.pago.Pago;
import com.ecodebystro.domain.model.pedido.Pedido;
import com.ecodebystro.domain.model.usuario.Cajero;
import com.ecodebystro.domain.model.usuario.Comensal;
import com.ecodebystro.domain.model.usuario.Usuario;
import com.ecodebystro.domain.payment.strategy.PaymentResult;
import com.ecodebystro.domain.payment.strategy.PaymentStrategy;
import com.ecodebystro.domain.repository.PagoRepository;
import com.ecodebystro.domain.repository.PedidoRepository;
import com.ecodebystro.domain.repository.UsuarioRepository;
import com.ecodebystro.presentation.dto.response.PagoResponseDTO;
import com.ecodebystro.presentation.dto.response.PedidoResponseDTO;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PagoServiceTest {

    @Mock
    private PagoRepository pagoRepository;
    @Mock
    private PedidoRepository pedidoRepository;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private PagoMapper pagoMapper;
    @Mock
    private PedidoMapper pedidoMapper;
    @Mock
    private FidelizacionService fidelizacionService;
    @Mock
    private NotificationBroker notificationBroker;
    @Mock
    private PaymentStrategy cashPaymentStrategy;
    @Mock
    private PaymentStrategy wompiDigitalStrategy;

    private PagoService pagoService;

    @BeforeEach
    void setUp() {
        Map<String, PaymentStrategy> strategies = new HashMap<>();
        strategies.put("cashPaymentStrategy", cashPaymentStrategy);
        strategies.put("wompiDigitalStrategy", wompiDigitalStrategy);
        
        pagoService = new PagoService(
                pagoRepository,
                pedidoRepository,
                usuarioRepository,
                pagoMapper,
                pedidoMapper,
                fidelizacionService,
                notificationBroker,
                strategies
        );
    }

    @Test
    void testIniciarPagoEfectivoExitoso() {
        Comensal comensal = Comensal.builder().puntosLoyalty(10).esInvitado(false).build();
        comensal.setEmail("gabriel@bystro.com");
        comensal.setId(1L);

        Pedido pedido = Pedido.builder()
                .estado(OrderStatus.PENDING_PAYMENT)
                .total(50000.0)
                .comensal(comensal)
                .build();
        pedido.setId(123L);

        when(pedidoRepository.findById(123L)).thenReturn(Optional.of(pedido));
        
        Pago savedPago = Pago.builder().id(10L).pedido(pedido).monto(50000.0).metodo(MetodoPago.CASH).exitoso(false).build();
        when(pagoRepository.save(any(Pago.class))).thenReturn(savedPago);

        PaymentResult payResult = new PaymentResult(
                false, null, "PENDING_CASHIER", null, "Pendiente de confirmacion fisica en caja");
        when(cashPaymentStrategy.procesarPago(eq(123L), eq(50000.0), any())).thenReturn(payResult);
        when(pedidoRepository.save(any(Pedido.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PedidoResponseDTO pedidoDto = PedidoResponseDTO.builder()
                .id(123L)
                .estado(OrderStatus.WAITING_CASHIER)
                .build();
        when(pedidoMapper.toResponseDTO(any(Pedido.class))).thenReturn(pedidoDto);

        PagoResponseDTO responseDto = PagoResponseDTO.builder().id(10L).monto(50000.0).exitoso(false).build();
        when(pagoMapper.toResponseDTO(savedPago)).thenReturn(responseDto);

        PagoResponseDTO result = pagoService.iniciarPago(123L, MetodoPago.CASH);

        assertNotNull(result);
        assertEquals(10L, result.getId());
        assertNull(result.getUrlRedireccion());
        assertEquals(OrderStatus.WAITING_CASHIER, pedido.getEstado());
        verify(pagoRepository, atLeastOnce()).save(any(Pago.class));
        verify(pedidoRepository, atLeastOnce()).save(pedido);
        verify(notificationBroker).notificarCajero(pedidoDto);
    }

    @Test
    void testIniciarPagoDigitalExitoso() {
        Comensal comensal = Comensal.builder().puntosLoyalty(10).esInvitado(false).build();
        comensal.setEmail("gabriel@bystro.com");
        comensal.setId(1L);

        Pedido pedido = Pedido.builder()
                .estado(OrderStatus.PENDING_PAYMENT)
                .total(85000.0)
                .comensal(comensal)
                .build();
        pedido.setId(456L);

        when(pedidoRepository.findById(456L)).thenReturn(Optional.of(pedido));

        Pago savedPago = Pago.builder().id(11L).pedido(pedido).monto(85000.0).metodo(MetodoPago.DIGITAL_CARD).exitoso(false).build();
        when(pagoRepository.save(any(Pago.class))).thenReturn(savedPago);

        PaymentResult payResult = new PaymentResult(true, "TRANS-WOMPI-456", "PENDING", "http://wompi-checkout.com", null);
        when(wompiDigitalStrategy.procesarPago(eq(456L), eq(85000.0), any())).thenReturn(payResult);

        PagoResponseDTO responseDto = PagoResponseDTO.builder().id(11L).monto(85000.0).exitoso(false).build();
        when(pagoMapper.toResponseDTO(savedPago)).thenReturn(responseDto);

        PagoResponseDTO result = pagoService.iniciarPago(456L, MetodoPago.DIGITAL_CARD);

        assertNotNull(result);
        assertEquals("http://wompi-checkout.com", result.getUrlRedireccion());
    }

    @Test
    void testIniciarPagoDigitalDeclinadoMantienePagoNoExitoso() {
        Comensal comensal = Comensal.builder().puntosLoyalty(0).esInvitado(false).build();
        comensal.setEmail("declinado@bystro.com");

        Pedido pedido = Pedido.builder()
                .estado(OrderStatus.PENDING_PAYMENT)
                .total(42000.0)
                .comensal(comensal)
                .build();
        pedido.setId(457L);

        when(pedidoRepository.findById(457L)).thenReturn(Optional.of(pedido));

        Pago savedPago = Pago.builder()
                .id(17L)
                .pedido(pedido)
                .monto(42000.0)
                .metodo(MetodoPago.DIGITAL_CARD)
                .exitoso(false)
                .build();
        when(pagoRepository.save(any(Pago.class))).thenReturn(savedPago);

        PaymentResult payResult = new PaymentResult(false, "TRANS-DECLINED-457", "DECLINED", null, "Pago rechazado");
        when(wompiDigitalStrategy.procesarPago(eq(457L), eq(42000.0), any())).thenReturn(payResult);

        PagoResponseDTO responseDto = PagoResponseDTO.builder().id(17L).monto(42000.0).exitoso(false).build();
        when(pagoMapper.toResponseDTO(savedPago)).thenReturn(responseDto);

        PagoResponseDTO result = pagoService.iniciarPago(457L, MetodoPago.DIGITAL_CARD);

        assertNotNull(result);
        assertFalse(result.getExitoso());
        assertNull(result.getUrlRedireccion());
        assertEquals("TRANS-DECLINED-457", savedPago.getTransaccionExternaId());
        verify(fidelizacionService, never()).acumularPuntos(any(), any());
    }

    @Test
    void testIniciarPagoPropagaPaymentExceptionDeEstrategia() {
        Comensal comensal = Comensal.builder().build();
        comensal.setEmail("error@bystro.com");

        Pedido pedido = Pedido.builder()
                .estado(OrderStatus.PENDING_PAYMENT)
                .total(60000.0)
                .comensal(comensal)
                .build();
        pedido.setId(458L);

        when(pedidoRepository.findById(458L)).thenReturn(Optional.of(pedido));
        when(pagoRepository.save(any(Pago.class))).thenAnswer(inv -> inv.getArgument(0));
        when(wompiDigitalStrategy.procesarPago(eq(458L), eq(60000.0), any()))
                .thenThrow(new PaymentException("Wompi no disponible"));

        assertThrows(PaymentException.class, () -> pagoService.iniciarPago(458L, MetodoPago.DIGITAL_CARD));
    }

    @Test
    void testIniciarPagoEstadoInvalido() {
        Pedido pedido = Pedido.builder()
                .estado(OrderStatus.DELIVERED) // Delivered no se puede pagar
                .total(85000.0)
                .build();
        pedido.setId(456L);

        when(pedidoRepository.findById(456L)).thenReturn(Optional.of(pedido));

        assertThrows(PaymentException.class, () -> pagoService.iniciarPago(456L, MetodoPago.DIGITAL_CARD));
    }

    @Test
    void testConfirmarEfectivoPorCajeroExitoso() {
        Cajero cajero = Cajero.builder().build();
        cajero.setId(2L);
        cajero.setRol(Rol.CAJERO);

        Comensal comensal = Comensal.builder().puntosLoyalty(10).esInvitado(false).build();
        comensal.setId(1L);

        Pedido pedido = Pedido.builder()
                .estado(OrderStatus.PENDING_PAYMENT)
                .total(30000.0)
                .comensal(comensal)
                .build();
        pedido.setId(789L);

        Pago pago = Pago.builder()
                .id(12L)
                .pedido(pedido)
                .monto(30000.0)
                .metodo(MetodoPago.CASH)
                .exitoso(false)
                .build();

        when(pagoRepository.findById(12L)).thenReturn(Optional.of(pago));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(cajero));
        when(pagoRepository.save(any(Pago.class))).thenReturn(pago);

        PagoResponseDTO responseDto = PagoResponseDTO.builder().id(12L).exitoso(true).build();
        when(pagoMapper.toResponseDTO(pago)).thenReturn(responseDto);

        PagoResponseDTO result = pagoService.confirmarEfectivo(12L, 2L);

        assertNotNull(result);
        assertTrue(result.getExitoso());
        assertEquals(OrderStatus.CONFIRMED, pedido.getEstado());
        verify(fidelizacionService).acumularPuntos(1L, 30000.0);
        verify(notificationBroker).notificarCambioEstado(any());
    }

    @Test
    void testConfirmarEfectivoPorRolInvalido() {
        Usuario mesero = new Usuario() {
            @Override
            public Rol getRol() {
                return Rol.MESERO;
            }
        };
        mesero.setId(3L);

        Pedido pedido = Pedido.builder()
                .estado(OrderStatus.PENDING_PAYMENT)
                .total(30000.0)
                .build();

        Pago pago = Pago.builder()
                .id(12L)
                .pedido(pedido)
                .monto(30000.0)
                .metodo(MetodoPago.CASH)
                .exitoso(false)
                .build();

        when(pagoRepository.findById(12L)).thenReturn(Optional.of(pago));
        when(usuarioRepository.findById(3L)).thenReturn(Optional.of(mesero));

        assertThrows(DominioException.class, () -> pagoService.confirmarEfectivo(12L, 3L));
    }

    @Test
    void testConfirmarPagoDigitalExitoso() {
        Comensal comensal = Comensal.builder().puntosLoyalty(10).esInvitado(false).build();
        comensal.setId(1L);

        Pedido pedido = Pedido.builder()
                .estado(OrderStatus.PENDING_PAYMENT)
                .total(40000.0)
                .comensal(comensal)
                .build();

        Pago pago = Pago.builder()
                .id(15L)
                .pedido(pedido)
                .transaccionExternaId("WOMPI-TX-777")
                .exitoso(false)
                .build();

        when(pagoRepository.findByTransaccionExternaId("WOMPI-TX-777")).thenReturn(Optional.of(pago));

        pagoService.confirmarPagoDigital("WOMPI-TX-777", true);

        assertTrue(pago.getExitoso());
        assertEquals(OrderStatus.CONFIRMED, pedido.getEstado());
        verify(fidelizacionService).acumularPuntos(1L, 40000.0);
        verify(notificationBroker).notificarCambioEstado(any());
    }

    @Test
    void testConfirmarPagoDigitalDeclinadoNoCambiaEstadoNiAcumulaPuntos() {
        Pedido pedido = Pedido.builder()
                .estado(OrderStatus.PENDING_PAYMENT)
                .total(40000.0)
                .build();

        Pago pago = Pago.builder()
                .id(16L)
                .pedido(pedido)
                .transaccionExternaId("WOMPI-TX-DECLINED")
                .exitoso(false)
                .build();

        when(pagoRepository.findByTransaccionExternaId("WOMPI-TX-DECLINED")).thenReturn(Optional.of(pago));

        pagoService.confirmarPagoDigital("WOMPI-TX-DECLINED", false);

        assertFalse(pago.getExitoso());
        assertEquals(OrderStatus.PENDING_PAYMENT, pedido.getEstado());
        verify(pagoRepository).save(pago);
        verify(fidelizacionService, never()).acumularPuntos(any(), any());
        verify(notificationBroker, never()).notificarCambioEstado(any());
    }

    @Test
    void testConfirmarPagoDigitalTransaccionNoEncontrada() {
        when(pagoRepository.findByTransaccionExternaId("WOMPI-NO-EXISTE")).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> pagoService.confirmarPagoDigital("WOMPI-NO-EXISTE", true)
        );
    }

    @Test
    void testObtenerHistorial() {
        Comensal comensal = Comensal.builder().build();
        comensal.setId(1L);

        Pago pago = Pago.builder().id(20L).exitoso(true).monto(15000.0).build();
        Pedido pedido = Pedido.builder().comensal(comensal).estado(OrderStatus.DELIVERED).build();
        pedido.asignarPago(pago);

        when(pedidoRepository.findByComensalIdAndEstado(1L, OrderStatus.DELIVERED)).thenReturn(List.of(pedido));
        
        PagoResponseDTO responseDto = PagoResponseDTO.builder().id(20L).monto(15000.0).build();
        when(pagoMapper.toResponseDTO(pago)).thenReturn(responseDto);

        List<PagoResponseDTO> result = pagoService.obtenerHistorial(1L);

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(20L, result.get(0).getId());
    }
}
