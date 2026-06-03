package com.ecodebystro.application.service;

import com.ecodebystro.application.mapper.NotificacionMapper;
import com.ecodebystro.domain.enums.Rol;
import com.ecodebystro.domain.enums.TipoSolicitud;
import com.ecodebystro.domain.exception.CooldownException;
import com.ecodebystro.domain.exception.DominioException;
import com.ecodebystro.domain.model.notificacion.NotificacionMesa;
import com.ecodebystro.domain.model.usuario.Staff;
import com.ecodebystro.domain.model.usuario.Usuario;
import com.ecodebystro.domain.repository.NotificacionMesaRepository;
import com.ecodebystro.domain.repository.UsuarioRepository;
import com.ecodebystro.infrastructure.redis.CarritoCacheRepository;
import com.ecodebystro.presentation.dto.response.NotificacionResponseDTO;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificacionService {

    private final NotificacionMesaRepository notificacionMesaRepository;
    private final UsuarioRepository usuarioRepository;
    private final CarritoCacheRepository carritoCacheRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final NotificacionMapper notificacionMapper;

    /**
     * Registra una solicitud de asistencia de mesa y publica evento al mesero.
     *
     * @param mesaId identificador de mesa
     * @param tipo tipo de solicitud
     * @param comensalId identificador del comensal solicitante
     * @return notificacion creada
     */
    @Transactional
    public NotificacionResponseDTO solicitarAsistencia(String mesaId, TipoSolicitud tipo, Long comensalId) {
        usuarioRepository.findById(comensalId)
                .orElseThrow(() -> new DominioException("Comensal no encontrado"));
        if (carritoCacheRepository.verificarCooldownMesa(mesaId)) {
            throw new CooldownException("La mesa debe esperar antes de solicitar nueva asistencia");
        }
        NotificacionMesa notificacion = NotificacionMesa.builder()
                .idMesa(mesaId)
                .tipoSolicitud(tipo)
                .atendida(false)
                .requiresLimpieza(TipoSolicitud.LIMPIEZA.equals(tipo))
                .build();
        NotificacionMesa guardada = notificacionMesaRepository.save(notificacion);
        carritoCacheRepository.registrarCooldownMesa(mesaId);
        NotificacionResponseDTO response = notificacionMapper.toResponseDTO(guardada);
        Long meseroId = usuarioRepository.findStaffByRol(Rol.MESERO).stream()
                .findFirst()
                .map(Staff::getId)
                .orElse(0L);
        messagingTemplate.convertAndSend("/topic/mesero/" + meseroId, response);
        return response;
    }

    /**
     * Marca una notificacion como atendida por un mesero.
     *
     * @param notificacionId identificador de notificacion
     * @param meseroId identificador del mesero
     * @return notificacion actualizada
     */
    @Transactional
    public NotificacionResponseDTO marcarAtendida(Long notificacionId, Long meseroId) {
        Usuario usuario = usuarioRepository.findById(meseroId)
                .orElseThrow(() -> new DominioException("Mesero no encontrado"));
        if (!Rol.MESERO.equals(usuario.getRol())) {
            throw new DominioException("Solo un mesero puede atender solicitudes de mesa");
        }
        NotificacionMesa notificacion = notificacionMesaRepository.findById(notificacionId)
                .orElseThrow(() -> new DominioException("Notificacion no encontrada"));
        notificacion.setAtendida(true);
        return notificacionMapper.toResponseDTO(notificacionMesaRepository.save(notificacion));
    }

    /**
     * Obtiene solicitudes pendientes para panel de mesero.
     *
     * @return notificaciones pendientes
     */
    @Transactional(readOnly = true)
    public List<NotificacionResponseDTO> obtenerPendientes() {
        return notificacionMesaRepository.findAllByAtendidaFalseOrderByFechaSolicitudAsc().stream()
                .map(notificacionMapper::toResponseDTO)
                .toList();
    }
}
