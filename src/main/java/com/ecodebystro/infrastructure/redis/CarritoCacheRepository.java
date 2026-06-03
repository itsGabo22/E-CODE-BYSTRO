package com.ecodebystro.infrastructure.redis;

import com.ecodebystro.domain.exception.DominioException;
import com.ecodebystro.presentation.dto.request.DetallePedidoDTO;
import com.ecodebystro.util.Constants;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class CarritoCacheRepository {

    private static final TypeReference<List<DetallePedidoDTO>> DETALLE_PEDIDO_LIST_TYPE = new TypeReference<>() {
    };

    private final RedisTemplate<String, String> redisTemplate;
    private final ObjectMapper objectMapper;

    /**
     * Guarda el carrito temporal de una mesa con TTL de 1 hora.
     *
     * @param mesaId identificador de mesa
     * @param items items actuales del carrito
     */
    public void guardarCarrito(String mesaId, List<DetallePedidoDTO> items) {
        try {
            redisTemplate.opsForValue().set(
                    cartKey(mesaId),
                    objectMapper.writeValueAsString(items),
                    Duration.ofSeconds(Constants.CART_TTL_SECONDS)
            );
        } catch (JsonProcessingException ex) {
            throw new DominioException("No fue posible serializar el carrito");
        }
    }

    /**
     * Obtiene el carrito temporal de una mesa.
     *
     * @param mesaId identificador de mesa
     * @return carrito si existe en Redis
     */
    public Optional<List<DetallePedidoDTO>> obtenerCarrito(String mesaId) {
        String payload = redisTemplate.opsForValue().get(cartKey(mesaId));
        if (payload == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(objectMapper.readValue(payload, DETALLE_PEDIDO_LIST_TYPE));
        } catch (JsonProcessingException ex) {
            throw new DominioException("No fue posible deserializar el carrito");
        }
    }

    /**
     * Elimina el carrito temporal de una mesa.
     *
     * @param mesaId identificador de mesa
     */
    public void limpiarCarrito(String mesaId) {
        redisTemplate.delete(cartKey(mesaId));
    }

    /**
     * Verifica si una mesa esta en cooldown para notificaciones.
     *
     * @param mesaId identificador de mesa
     * @return true si existe cooldown activo
     */
    public Boolean verificarCooldownMesa(String mesaId) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(cooldownMesaKey(mesaId)));
    }

    /**
     * Registra cooldown de 2 minutos para una mesa.
     *
     * @param mesaId identificador de mesa
     */
    public void registrarCooldownMesa(String mesaId) {
        redisTemplate.opsForValue().set(
                cooldownMesaKey(mesaId),
                "1",
                Duration.ofSeconds(Constants.COOLDOWN_MESA_TTL_SECONDS)
        );
    }

    private String cartKey(String mesaId) {
        return Constants.CART_KEY_PREFIX + mesaId;
    }

    private String cooldownMesaKey(String mesaId) {
        return Constants.COOLDOWN_MESA_KEY_PREFIX + mesaId;
    }
}
