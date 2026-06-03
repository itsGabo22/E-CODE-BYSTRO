package com.ecodebystro.domain.repository;

import com.ecodebystro.domain.model.pago.Pago;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Puerto de persistencia para pagos.
 */
public interface PagoRepository extends JpaRepository<Pago, Long> {

    /**
     * Busca el pago asociado a un pedido.
     *
     * @param pedidoId identificador del pedido
     * @return pago encontrado si existe
     */
    Optional<Pago> findByPedidoId(Long pedidoId);

    /**
     * Busca un pago por transaccion externa.
     *
     * @param transaccionExternaId identificador de la pasarela
     * @return pago encontrado si existe
     */
    Optional<Pago> findByTransaccionExternaId(String transaccionExternaId);

    /**
     * Suma pagos exitosos de una fecha.
     *
     * @param fecha fecha local consultada
     * @return total recaudado o cero
     */
    @Query("""
            select coalesce(sum(p.monto), 0.0) from Pago p
            where p.exitoso = true
              and cast(p.fechaTransaccion as localdate) = :fecha
            """)
    Double sumPagosExitososByFecha(@Param("fecha") LocalDate fecha);
}
