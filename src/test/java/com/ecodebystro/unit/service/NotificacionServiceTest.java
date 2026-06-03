package com.ecodebystro.unit.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ecodebystro.application.mapper.NotificacionMapper;
import com.ecodebystro.application.service.NotificacionService;
import com.ecodebystro.domain.enums.Rol;
import com.ecodebystro.domain.enums.TipoSolicitud;
import com.ecodebystro.domain.exception.CooldownException;
import com.ecodebystro.domain.exception.DominioException;
import com.ecodebystro.domain.model.notificacion.NotificacionMesa;
import com.ecodebystro.domain.model.usuario.Comensal;
import com.ecodebystro.domain.model.usuario.Mesero;
import com.ecodebystro.domain.model.usuario.Usuario;
import com.ecodebystro.domain.repository.NotificacionMesaRepository;
import com.ecodebystro.domain.repository.UsuarioRepository;
import com.ecodebystro.infrastructure.redis.CarritoCacheRepository;
import com.ecodebystro.presentation.dto.response.NotificacionResponseDTO;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

@ExtendWith(MockitoExtension.class)
class NotificacionServiceTest {

    @Mock
    private NotificacionMesaRepository notificacionMesaRepository;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private CarritoCacheRepository carritoCacheRepository;
    @Mock
    private SimpMessagingTemplate messagingTemplate;
    @Mock
    private NotificacionMapper notificacionMapper;

    private NotificacionService notificacionService;

    @BeforeEach
    void setUp() {
        notificacionService = new NotificacionService(
                notificacionMesaRepository,
                usuarioRepository,
                carritoCacheRepository,
                messagingTemplate,
                notificacionMapper
        );
    }

    @Test
    void testSolicitarAsistenciaLimpiezaRegistraCooldownYNotificaMesero() {
        Comensal comensal = Comensal.builder().id(1L).build();
        Mesero mesero = Mesero.builder().id(7L).build();
        NotificacionMesa guardada = NotificacionMesa.builder()
                .id(10L)
                .idMesa("MESA-1")
                .tipoSolicitud(TipoSolicitud.LIMPIEZA)
                .atendida(false)
                .requiresLimpieza(true)
                .build();
        NotificacionResponseDTO response = NotificacionResponseDTO.builder()
                .id(10L)
                .idMesa("MESA-1")
                .tipoSolicitud(TipoSolicitud.LIMPIEZA)
                .atendida(false)
                .requiresLimpieza(true)
                .build();

        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(comensal));
        when(carritoCacheRepository.verificarCooldownMesa("MESA-1")).thenReturn(false);
        when(notificacionMesaRepository.save(any(NotificacionMesa.class))).thenReturn(guardada);
        when(notificacionMapper.toResponseDTO(guardada)).thenReturn(response);
        when(usuarioRepository.findStaffByRol(Rol.MESERO)).thenReturn(List.of(mesero));

        NotificacionResponseDTO result = notificacionService.solicitarAsistencia(
                "MESA-1",
                TipoSolicitud.LIMPIEZA,
                1L
        );

        assertEquals(10L, result.getId());
        assertTrue(result.getRequiresLimpieza());
        verify(carritoCacheRepository).registrarCooldownMesa("MESA-1");
        verify(messagingTemplate).convertAndSend("/topic/mesero/7", response);
    }

    @Test
    void testSolicitarAsistenciaSinMeseroUsaTopicFallback() {
        Comensal comensal = Comensal.builder().id(1L).build();
        NotificacionMesa guardada = NotificacionMesa.builder()
                .id(11L)
                .idMesa("MESA-2")
                .tipoSolicitud(TipoSolicitud.SERVILLETAS)
                .atendida(false)
                .requiresLimpieza(false)
                .build();
        NotificacionResponseDTO response = NotificacionResponseDTO.builder()
                .id(11L)
                .idMesa("MESA-2")
                .requiresLimpieza(false)
                .build();

        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(comensal));
        when(carritoCacheRepository.verificarCooldownMesa("MESA-2")).thenReturn(false);
        when(notificacionMesaRepository.save(any(NotificacionMesa.class))).thenReturn(guardada);
        when(notificacionMapper.toResponseDTO(guardada)).thenReturn(response);
        when(usuarioRepository.findStaffByRol(Rol.MESERO)).thenReturn(List.of());

        NotificacionResponseDTO result = notificacionService.solicitarAsistencia(
                "MESA-2",
                TipoSolicitud.SERVILLETAS,
                1L
        );

        assertFalse(result.getRequiresLimpieza());
        verify(messagingTemplate).convertAndSend("/topic/mesero/0", response);
    }

    @Test
    void testSolicitarAsistenciaEnCooldownLanzaExcepcion() {
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(Comensal.builder().id(1L).build()));
        when(carritoCacheRepository.verificarCooldownMesa("MESA-1")).thenReturn(true);

        assertThrows(
                CooldownException.class,
                () -> notificacionService.solicitarAsistencia("MESA-1", TipoSolicitud.LLAMAR_MESERO, 1L)
        );

        verify(notificacionMesaRepository, never()).save(any(NotificacionMesa.class));
        verify(carritoCacheRepository, never()).registrarCooldownMesa("MESA-1");
    }

    @Test
    void testSolicitarAsistenciaComensalNoEncontrado() {
        when(usuarioRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(
                DominioException.class,
                () -> notificacionService.solicitarAsistencia("MESA-1", TipoSolicitud.LIMPIEZA, 99L)
        );

        verify(carritoCacheRepository, never()).verificarCooldownMesa("MESA-1");
    }

    @Test
    void testMarcarAtendidaPorMesero() {
        Mesero mesero = Mesero.builder().id(2L).build();
        mesero.setRol(Rol.MESERO);
        NotificacionMesa notificacion = NotificacionMesa.builder()
                .id(5L)
                .atendida(false)
                .build();
        NotificacionResponseDTO response = NotificacionResponseDTO.builder()
                .id(5L)
                .atendida(true)
                .build();

        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(mesero));
        when(notificacionMesaRepository.findById(5L)).thenReturn(Optional.of(notificacion));
        when(notificacionMesaRepository.save(notificacion)).thenReturn(notificacion);
        when(notificacionMapper.toResponseDTO(notificacion)).thenReturn(response);

        NotificacionResponseDTO result = notificacionService.marcarAtendida(5L, 2L);

        assertTrue(result.getAtendida());
        assertTrue(notificacion.getAtendida());
    }

    @Test
    void testMarcarAtendidaRechazaRolNoMesero() {
        Usuario cajero = new Usuario() {
            @Override
            public Rol getRol() {
                return Rol.CAJERO;
            }
        };
        cajero.setId(3L);
        when(usuarioRepository.findById(3L)).thenReturn(Optional.of(cajero));

        assertThrows(DominioException.class, () -> notificacionService.marcarAtendida(5L, 3L));

        verify(notificacionMesaRepository, never()).findById(5L);
    }

    @Test
    void testObtenerPendientesOrdenadas() {
        NotificacionMesa primera = NotificacionMesa.builder().id(1L).build();
        NotificacionMesa segunda = NotificacionMesa.builder().id(2L).build();
        NotificacionResponseDTO dto1 = NotificacionResponseDTO.builder().id(1L).build();
        NotificacionResponseDTO dto2 = NotificacionResponseDTO.builder().id(2L).build();

        when(notificacionMesaRepository.findAllByAtendidaFalseOrderByFechaSolicitudAsc())
                .thenReturn(List.of(primera, segunda));
        when(notificacionMapper.toResponseDTO(primera)).thenReturn(dto1);
        when(notificacionMapper.toResponseDTO(segunda)).thenReturn(dto2);

        List<NotificacionResponseDTO> result = notificacionService.obtenerPendientes();

        assertEquals(List.of(dto1, dto2), result);
    }
}
