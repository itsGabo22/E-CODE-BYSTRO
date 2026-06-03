package com.ecodebystro.unit.redis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ecodebystro.domain.exception.DominioException;
import com.ecodebystro.infrastructure.redis.CarritoCacheRepository;
import com.ecodebystro.presentation.dto.request.DetallePedidoDTO;
import com.ecodebystro.util.Constants;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

@ExtendWith(MockitoExtension.class)
class CarritoCacheRepositoryTest {

    @Mock
    private RedisTemplate<String, String> redisTemplate;
    @Mock
    private ValueOperations<String, String> valueOperations;
    @Mock
    private ObjectMapper objectMapper;

    private CarritoCacheRepository carritoCacheRepository;

    @BeforeEach
    void setUp() {
        carritoCacheRepository = new CarritoCacheRepository(redisTemplate, objectMapper);
    }

    @Test
    void testGuardarCarritoSerializaYAplicaTtl() throws Exception {
        List<DetallePedidoDTO> items = List.of(DetallePedidoDTO.builder()
                .productoId(1L)
                .cantidad(2)
                .build());

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(objectMapper.writeValueAsString(items)).thenReturn("[{\"productoId\":1,\"cantidad\":2}]");

        carritoCacheRepository.guardarCarrito("MESA-1", items);

        verify(valueOperations).set(
                "cart:MESA-1",
                "[{\"productoId\":1,\"cantidad\":2}]",
                Duration.ofSeconds(Constants.CART_TTL_SECONDS)
        );
    }

    @Test
    void testGuardarCarritoConErrorJsonLanzaDominioException() throws Exception {
        List<DetallePedidoDTO> items = List.of(DetallePedidoDTO.builder().productoId(1L).build());
        JsonProcessingException jsonException = new JsonProcessingException("error") {
        };

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(objectMapper.writeValueAsString(items)).thenThrow(jsonException);

        assertThrows(DominioException.class, () -> carritoCacheRepository.guardarCarrito("MESA-1", items));
    }

    @Test
    void testObtenerCarritoExistente() throws Exception {
        List<DetallePedidoDTO> items = List.of(DetallePedidoDTO.builder()
                .productoId(3L)
                .cantidad(1)
                .build());

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("cart:MESA-1")).thenReturn("[{}]");
        when(objectMapper.readValue(eq("[{}]"), any(TypeReference.class))).thenReturn(items);

        Optional<List<DetallePedidoDTO>> result = carritoCacheRepository.obtenerCarrito("MESA-1");

        assertTrue(result.isPresent());
        assertEquals(3L, result.get().get(0).getProductoId());
    }

    @Test
    void testObtenerCarritoInexistente() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("cart:MESA-404")).thenReturn(null);

        Optional<List<DetallePedidoDTO>> result = carritoCacheRepository.obtenerCarrito("MESA-404");

        assertTrue(result.isEmpty());
    }

    @Test
    void testObtenerCarritoConJsonInvalidoLanzaDominioException() throws Exception {
        JsonProcessingException jsonException = new JsonProcessingException("error") {
        };

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("cart:MESA-1")).thenReturn("json-invalido");
        when(objectMapper.readValue(eq("json-invalido"), any(TypeReference.class))).thenThrow(jsonException);

        assertThrows(DominioException.class, () -> carritoCacheRepository.obtenerCarrito("MESA-1"));
    }

    @Test
    void testLimpiarCarritoEliminaKey() {
        carritoCacheRepository.limpiarCarrito("MESA-1");

        verify(redisTemplate).delete("cart:MESA-1");
    }

    @Test
    void testVerificarCooldownMesa() {
        when(redisTemplate.hasKey("cooldown:mesa:MESA-1")).thenReturn(true);
        when(redisTemplate.hasKey("cooldown:mesa:MESA-2")).thenReturn(false);

        assertTrue(carritoCacheRepository.verificarCooldownMesa("MESA-1"));
        assertFalse(carritoCacheRepository.verificarCooldownMesa("MESA-2"));
    }

    @Test
    void testRegistrarCooldownMesaAplicaTtl() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);

        carritoCacheRepository.registrarCooldownMesa("MESA-1");

        verify(valueOperations).set(
                "cooldown:mesa:MESA-1",
                "1",
                Duration.ofSeconds(Constants.COOLDOWN_MESA_TTL_SECONDS)
        );
    }
}
