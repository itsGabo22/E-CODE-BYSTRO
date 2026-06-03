package com.ecodebystro.unit.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.ecodebystro.application.service.AuthService;
import com.ecodebystro.domain.enums.Rol;
import com.ecodebystro.domain.exception.DominioException;
import com.ecodebystro.domain.model.usuario.Comensal;
import com.ecodebystro.domain.model.usuario.Cocinero;
import com.ecodebystro.domain.model.usuario.Mesero;
import com.ecodebystro.domain.model.usuario.Cajero;
import com.ecodebystro.domain.model.usuario.Administrador;
import com.ecodebystro.domain.model.usuario.Usuario;
import com.ecodebystro.domain.repository.UsuarioRepository;
import com.ecodebystro.infrastructure.security.JwtConfig;
import com.ecodebystro.infrastructure.security.JwtTokenProvider;
import com.ecodebystro.presentation.dto.request.LoginRequestDTO;
import com.ecodebystro.presentation.dto.request.RegisterRequestDTO;
import com.ecodebystro.presentation.dto.response.AuthResponseDTO;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @Mock
    private JwtConfig jwtConfig;

    @InjectMocks
    private AuthService authService;

    private Comensal comensal;

    @BeforeEach
    void setUp() {
        comensal = Comensal.builder()
                .puntosLoyalty(0)
                .esInvitado(false)
                .rol(Rol.COMENSAL)
                .build();
        comensal.setId(1L);
        comensal.setNombre("Gabriel Tester");
        comensal.setEmail("gabriel@bystro.com");
        comensal.setPasswordHash("encoded-pwd");
    }

    @Test
    void testLoginExitoso() {
        LoginRequestDTO request = LoginRequestDTO.builder()
                .email("gabriel@bystro.com")
                .password("pass123")
                .build();

        when(usuarioRepository.findByEmail(request.getEmail())).thenReturn(Optional.of(comensal));
        when(jwtTokenProvider.generarToken(1L, Rol.COMENSAL, null, false)).thenReturn("jwt-token");
        when(jwtConfig.getExpiration()).thenReturn(3600L);

        AuthResponseDTO response = authService.login(request);

        assertNotNull(response);
        assertEquals("jwt-token", response.getToken());
        assertEquals(3600L, response.getExpiresIn());
        assertEquals(1L, response.getUserId());
        assertEquals(Rol.COMENSAL, response.getRol());
        assertEquals("Gabriel Tester", response.getNombre());

        verify(authenticationManager).authenticate(any());
    }

    @Test
    void testLoginUsuarioNoEncontrado() {
        LoginRequestDTO request = LoginRequestDTO.builder()
                .email("inexistente@bystro.com")
                .password("pass123")
                .build();

        when(usuarioRepository.findByEmail(request.getEmail())).thenReturn(Optional.empty());

        assertThrows(DominioException.class, () -> authService.login(request));
    }

    @Test
    void testRegistrarExitosoComensal() {
        RegisterRequestDTO request = RegisterRequestDTO.builder()
                .nombre("Gabriel Tester")
                .email("gabriel@bystro.com")
                .password("pass123")
                .rol(Rol.COMENSAL)
                .build();

        when(usuarioRepository.existsByEmail(request.getEmail())).thenReturn(false);
        when(passwordEncoder.encode(request.getPassword())).thenReturn("encoded-pwd");
        
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocation -> {
            Usuario u = invocation.getArgument(0);
            u.setId(1L);
            u.setRol(Rol.COMENSAL);
            return u;
        });

        when(jwtTokenProvider.generarToken(1L, Rol.COMENSAL, null, false)).thenReturn("jwt-token");
        when(jwtConfig.getExpiration()).thenReturn(3600L);

        AuthResponseDTO response = authService.registrar(request);

        assertNotNull(response);
        assertEquals("jwt-token", response.getToken());
        assertEquals(Rol.COMENSAL, response.getRol());
        verify(usuarioRepository).save(any(Usuario.class));
    }

    @Test
    void testRegistrarCocinero() {
        RegisterRequestDTO request = RegisterRequestDTO.builder()
                .nombre("Chef")
                .email("chef@bystro.com")
                .password("pass123")
                .rol(Rol.COCINERO)
                .build();

        when(usuarioRepository.existsByEmail(request.getEmail())).thenReturn(false);
        when(passwordEncoder.encode(request.getPassword())).thenReturn("encoded-pwd");
        
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocation -> {
            Usuario u = invocation.getArgument(0);
            u.setId(2L);
            u.setRol(Rol.COCINERO);
            return u;
        });

        when(jwtTokenProvider.generarToken(2L, Rol.COCINERO, null, false)).thenReturn("jwt-token-chef");
        when(jwtConfig.getExpiration()).thenReturn(3600L);

        AuthResponseDTO response = authService.registrar(request);

        assertNotNull(response);
        assertEquals(Rol.COCINERO, response.getRol());
    }

    @Test
    void testRegistrarEmailYaExiste() {
        RegisterRequestDTO request = RegisterRequestDTO.builder()
                .nombre("Gabriel Tester")
                .email("gabriel@bystro.com")
                .password("pass123")
                .rol(Rol.COMENSAL)
                .build();

        when(usuarioRepository.existsByEmail(request.getEmail())).thenReturn(true);

        assertThrows(DominioException.class, () -> authService.registrar(request));
    }
}
