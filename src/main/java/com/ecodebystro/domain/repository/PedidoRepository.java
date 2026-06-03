package com.ecodebystro.domain.repository;

import com.ecodebystro.domain.enums.OrderStatus;
import com.ecodebystro.domain.model.pedido.Pedido;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Puerto de persistencia para pedidos.
 */
public interface PedidoRepository extends JpaRepository<Pedido, Long> {

    /**
     * Busca pedidos por estado.
     *
     * @param estado estado del pedido
     * @return pedidos encontrados
     */
    List<Pedido> findByEstado(OrderStatus estado);

    /**
     * Busca historial de pedidos de un comensal.
     *
     * @param comensalId identificador del comensal
     * @return pedidos del comensal
     */
    List<Pedido> findByComensalId(Long comensalId);

    /**
     * Busca pedidos de un comensal filtrados por estado.
     *
     * @param comensalId identificador del comensal
     * @param estado estado consultado
     * @return pedidos encontrados
     */
    List<Pedido> findByComensalIdAndEstado(Long comensalId, OrderStatus estado);

    /**
     * Busca pedidos de una mesa.
     *
     * @param idMesa identificador QR o logico de mesa
     * @return pedidos asociados
     */
    List<Pedido> findByIdMesa(String idMesa);

    /**
     * Busca pedidos no finalizados de una mesa.
     *
     * @param idMesa identificador QR o logico de mesa
     * @return pedidos activos
     */
    @Query("""
            select p from Pedido p
            where p.idMesa = :idMesa
              and p.estado not in (com.ecodebystro.domain.enums.OrderStatus.DELIVERED,
                                   com.ecodebystro.domain.enums.OrderStatus.CANCELLED)
            """)
    List<Pedido> findPedidosActivosPorMesa(@Param("idMesa") String idMesa);

    /**
     * Cuenta pedidos por estado y fecha de creacion.
     *
     * @param estado estado consultado
     * @param fecha fecha local consultada
     * @return cantidad de pedidos
     */
    @Query("""
            select count(p) from Pedido p
            where p.estado = :estado
              and cast(p.fechaCreacion as localdate) = :fecha
            """)
    Long contarPorEstadoYFecha(@Param("estado") OrderStatus estado, @Param("fecha") LocalDate fecha);

    /**
     * Suma ventas por estado y fecha de creacion.
     *
     * @param estado estado consultado
     * @param fecha fecha local consultada
     * @return suma total o cero si no hay datos
     */
    @Query("""
            select coalesce(sum(p.total), 0.0) from Pedido p
            where p.estado = :estado
              and cast(p.fechaCreacion as localdate) = :fecha
            """)
    Double sumTotalByEstadoAndFecha(@Param("estado") OrderStatus estado, @Param("fecha") LocalDate fecha);

    /**
     * Cuenta pedidos creados en una fecha.
     *
     * @param fecha fecha local consultada
     * @return cantidad de pedidos
     */
    @Query("""
            select count(p) from Pedido p
            where cast(p.fechaCreacion as localdate) = :fecha
            """)
    Long countByFecha(@Param("fecha") LocalDate fecha);

    /**
     * Cuenta pedidos por estado.
     *
     * @param estados estados consultados
     * @return proyeccion de conteos
     */
    @Query("""
            select p.estado as estado, count(p) as cantidad
            from Pedido p
            where p.estado in :estados
            group by p.estado
            """)
    List<EstadoPedidoProjection> countByEstados(@Param("estados") Collection<OrderStatus> estados);

    /**
     * Cuenta pedidos por hora para una fecha.
     *
     * @param fecha fecha local consultada
     * @return proyeccion hora-cantidad
     */
    @Query("""
            select hour(p.fechaCreacion) as hora, count(p) as cantidad
            from Pedido p
            where cast(p.fechaCreacion as localdate) = :fecha
            group by hour(p.fechaCreacion)
            """)
    List<PedidosPorHoraProjection> countPedidosPorHora(@Param("fecha") LocalDate fecha);

    interface EstadoPedidoProjection {
        OrderStatus getEstado();

        Long getCantidad();
    }

    interface PedidosPorHoraProjection {
        Integer getHora();

        Long getCantidad();
    }
}
