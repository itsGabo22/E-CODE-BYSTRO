package com.ecodebystro.domain.repository;

import com.ecodebystro.domain.model.notificacion.NotificacionMesa;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Puerto de persistencia para solicitudes de mesa.
 */
public interface NotificacionMesaRepository extends JpaRepository<NotificacionMesa, Long> {

    /**
     * Busca solicitudes pendientes de una mesa.
     *
     * @param idMesa identificador de mesa
     * @return notificaciones sin atender
     */
    List<NotificacionMesa> findByIdMesaAndAtendidaFalse(String idMesa);

    /**
     * Lista la cola de meseros ordenada por antiguedad.
     *
     * @return notificaciones pendientes
     */
    List<NotificacionMesa> findAllByAtendidaFalseOrderByFechaSolicitudAsc();
}
