package com.ecodebystro.unit.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.ecodebystro.application.mapper.PedidoMapper;
import com.ecodebystro.application.service.FidelizacionService;
import com.ecodebystro.application.service.NotificationBroker;
import com.ecodebystro.application.service.PedidoService;
import com.ecodebystro.domain.enums.MetodoPago;
import com.ecodebystro.domain.enums.OrderStatus;
import com.ecodebystro.domain.enums.Rol;
import com.ecodebystro.domain.exception.DominioException;
import com.ecodebystro.domain.model.menu.Categoria;
import com.ecodebystro.domain.model.menu.Producto;
import com.ecodebystro.domain.model.pago.Pago;
import com.ecodebystro.domain.model.pedido.Pedido;
import com.ecodebystro.domain.model.usuario.Cocinero;
import com.ecodebystro.domain.model.usuario.Comensal;
import com.ecodebystro.domain.model.usuario.Mesero;
import com.ecodebystro.domain.model.usuario.Usuario;
import com.ecodebystro.domain.repository.PagoRepository;
import com.ecodebystro.domain.repository.PedidoRepository;
import com.ecodebystro.domain.repository.ProductoRepository;
import com.ecodebystro.domain.repository.UsuarioRepository;
import com.ecodebystro.infrastructure.redis.CarritoCacheRepository;
import com.ecodebystro.presentation.dto.request.AgregarProductoRequestDTO;
import com.ecodebystro.presentation.dto.response.PedidoResponseDTO;
import java.util.Collections;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PedidoServiceTest {

    @Mock
    private PedidoRepository pedidoRepository;
    @Mock
    private ProductoRepository productoRepository;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private PagoRepository pagoRepository;
    @Mock
    private CarritoCacheRepository carritoCacheRepository;
    @Mock
    private PedidoMapper pedidoMapper;
    @Mock
    private FidelizacionService fidelizacionService;
    @Mock
    private NotificationBroker notificationBroker;

    @InjectMocks
    private PedidoService pedidoService;

    @Test
    void testCrearPedidoVacioExitoso() {
        Comensal comensal = Comensal.builder().build();
        comensal.setId(1L);

        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(comensal));
        when(carritoCacheRepository.obtenerCarrito("MESA-1")).thenReturn(Optional.of(Collections.emptyList()));
        
        when(pedidoRepository.save(any(Pedido.class))).thenAnswer(inv -> {
            Pedido p = inv.getArgument(0);
            p.setId(100L);
            return p;
        });

        PedidoResponseDTO responseDto = PedidoResponseDTO.builder().id(100L).idMesa("MESA-1").build();
        when(pedidoMapper.toResponseDTO(any(Pedido.class))).thenReturn(responseDto);

        PedidoResponseDTO result = pedidoService.crearPedido("MESA-1", 1L);

        assertNotNull(result);
        assertEquals(100L, result.getId());
        verify(carritoCacheRepository).limpiarCarrito("MESA-1");
    }

    @Test
    void testAgregarProductoExitoso() {
        Pedido pedido = Pedido.builder().estado(OrderStatus.PENDING_PAYMENT).total(0.0).build();
        pedido.setId(10L);

        Categoria categoria = Categoria.builder().activa(true).build();
        Producto producto = Producto.builder().nombre("Pizza").precio(12000.0).agotado(false).categoria(categoria).build();
        producto.setId(2L);

        when(pedidoRepository.findById(10L)).thenReturn(Optional.of(pedido));
        when(productoRepository.findById(2L)).thenReturn(Optional.of(producto));
        when(pedidoRepository.save(any(Pedido.class))).thenReturn(pedido);

        AgregarProductoRequestDTO req = AgregarProductoRequestDTO.builder()
                .productoId(2L)
                .cantidad(2)
                .instruccionesEspeciales("Sin cebolla")
                .build();

        pedidoService.agregarProducto(10L, req);

        assertEquals(1, pedido.getDetalles().size());
        assertEquals(24000.0, pedido.getTotal());
    }

    @Test
    void testAgregarProductoEstadoInvalido() {
        Pedido pedido = Pedido.builder().estado(OrderStatus.CONFIRMED).total(10000.0).build();
        pedido.setId(10L);

        when(pedidoRepository.findById(10L)).thenReturn(Optional.of(pedido));

        AgregarProductoRequestDTO req = AgregarProductoRequestDTO.builder()
                .productoId(2L)
                .cantidad(2)
                .build();

        assertThrows(DominioException.class, () -> pedidoService.agregarProducto(10L, req));
    }

    @Test
    void testConfirmarPedidoEfectivo() {
        Comensal comensal = Comensal.builder().build();
        comensal.setId(1L);

        Pedido pedido = Pedido.builder()
                .estado(OrderStatus.PENDING_PAYMENT)
                .total(15000.0)
                .comensal(comensal)
                .build();
        pedido.setId(10L);

        when(pedidoRepository.findById(10L)).thenReturn(Optional.of(pedido));
        when(pedidoRepository.save(any(Pedido.class))).thenReturn(pedido);

        PedidoResponseDTO responseDto = PedidoResponseDTO.builder().id(10L).estado(OrderStatus.WAITING_CASHIER).build();
        when(pedidoMapper.toResponseDTO(pedido)).thenReturn(responseDto);

        PedidoResponseDTO result = pedidoService.confirmarPedido(10L, MetodoPago.CASH);

        assertNotNull(result);
        assertEquals(OrderStatus.WAITING_CASHIER, result.getEstado());
        verify(pagoRepository).save(any(Pago.class));
    }

    @Test
    void testCambiarEstadoPorCocineroExitoso() {
        Cocinero cocinero = Cocinero.builder().build();
        cocinero.setId(5L);
        cocinero.setRol(Rol.COCINERO);

        Pedido pedido = Pedido.builder().estado(OrderStatus.CONFIRMED).build();
        pedido.setId(10L);

        when(pedidoRepository.findById(10L)).thenReturn(Optional.of(pedido));
        when(usuarioRepository.findById(5L)).thenReturn(Optional.of(cocinero));
        when(pedidoRepository.save(any(Pedido.class))).thenReturn(pedido);

        PedidoResponseDTO responseDto = PedidoResponseDTO.builder().id(10L).estado(OrderStatus.PREPARING).build();
        when(pedidoMapper.toResponseDTO(pedido)).thenReturn(responseDto);

        PedidoResponseDTO result = pedidoService.cambiarEstado(10L, OrderStatus.PREPARING, 5L);

        assertNotNull(result);
        assertEquals(OrderStatus.PREPARING, result.getEstado());
        verify(notificationBroker).notificarCambioEstado(any());
    }

    @Test
    void testCambiarEstadoPorMeseroEntregar() {
        Mesero mesero = Mesero.builder().build();
        mesero.setId(6L);
        mesero.setRol(Rol.MESERO);

        Pedido pedido = Pedido.builder().estado(OrderStatus.READY).build();
        pedido.setId(10L);

        when(pedidoRepository.findById(10L)).thenReturn(Optional.of(pedido));
        when(usuarioRepository.findById(6L)).thenReturn(Optional.of(mesero));
        when(pedidoRepository.save(any(Pedido.class))).thenReturn(pedido);

        PedidoResponseDTO responseDto = PedidoResponseDTO.builder().id(10L).estado(OrderStatus.DELIVERED).build();
        when(pedidoMapper.toResponseDTO(pedido)).thenReturn(responseDto);

        PedidoResponseDTO result = pedidoService.cambiarEstado(10L, OrderStatus.DELIVERED, 6L);

        assertNotNull(result);
        assertEquals(OrderStatus.DELIVERED, result.getEstado());
    }
}
