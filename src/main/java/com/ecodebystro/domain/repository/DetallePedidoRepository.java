package com.ecodebystro.domain.repository;

import com.ecodebystro.domain.model.pedido.DetallePedido;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Puerto de persistencia para detalles de pedido.
 */
public interface DetallePedidoRepository extends JpaRepository<DetallePedido, Long> {

    /**
     * Obtiene productos mas vendidos en una fecha.
     *
     * @param fecha fecha local consultada
     * @param pageable limite y orden de resultados
     * @return proyeccion de producto y cantidad vendida
     */
    @Query("""
            select d.producto.nombre as nombre, sum(d.cantidad) as cantidadVendida
            from DetallePedido d
            where cast(d.pedido.fechaCreacion as localdate) = :fecha
              and d.pedido.estado = com.ecodebystro.domain.enums.OrderStatus.DELIVERED
            group by d.producto.nombre
            order by sum(d.cantidad) desc
            """)
    List<TopProductoProjection> findTopProductosByFecha(@Param("fecha") LocalDate fecha, Pageable pageable);

    interface TopProductoProjection {
        String getNombre();

        Long getCantidadVendida();
    }
}
