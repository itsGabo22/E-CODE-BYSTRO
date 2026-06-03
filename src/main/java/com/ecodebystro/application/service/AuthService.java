package com.ecodebystro.application.service;

import com.ecodebystro.domain.enums.Rol;
import com.ecodebystro.domain.exception.DominioException;
import com.ecodebystro.domain.model.usuario.Administrador;
import com.ecodebystro.domain.model.usuario.Cajero;
import com.ecodebystro.domain.model.usuario.Cocinero;
import com.ecodebystro.domain.model.usuario.Comensal;
import com.ecodebystro.domain.model.usuario.Mesero;
import com.ecodebystro.domain.model.usuario.Usuario;
import com.ecodebystro.domain.repository.UsuarioRepository;
import com.ecodebystro.infrastructure.security.JwtConfig;
import com.ecodebystro.infrastructure.security.JwtTokenProvider;
import com.ecodebystro.presentation.dto.request.LoginRequestDTO;
import com.ecodebystro.presentation.dto.request.RegisterRequestDTO;
import com.ecodebystro.presentation.dto.response.AuthResponseDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final JwtConfig jwtConfig;

    /**
     * Autentica credenciales y entrega token JWT.
     *
     * @param request credenciales del usuario
     * @return respuesta con token y datos basicos
     */
    public AuthResponseDTO login(LoginRequestDTO request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );
        Usuario usuario = usuarioRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new DominioException("Usuario no encontrado"));
        return construirRespuesta(usuario);
    }

    /**
     * Registra un usuario inicial del rol solicitado.
     *
     * @param request datos de registro
     * @return respuesta autenticada del nuevo usuario
     */
    @Transactional
    public AuthResponseDTO registrar(RegisterRequestDTO request) {
        if (usuarioRepository.existsByEmail(request.getEmail())) {
            throw new DominioException("El email ya esta registrado");
        }
        Rol rol = resolverRol(request.getRol());
        Usuario usuario = crearUsuario(rol);
        usuario.setRol(rol);
        usuario.setNombre(request.getNombre());
        usuario.setEmail(request.getEmail());
        usuario.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        Usuario guardado = usuarioRepository.save(usuario);
        guardado.setRol(resolverRol(guardado.getRol(), rol));
        return construirRespuesta(guardado);
    }

    private Usuario crearUsuario(Rol rol) {
        return switch (rol) {
            case COMENSAL -> Comensal.builder().puntosLoyalty(0).esInvitado(false).build();
            case COCINERO -> Cocinero.builder().build();
            case MESERO -> Mesero.builder().build();
            case CAJERO -> Cajero.builder().build();
            case ADMIN -> Administrador.builder().nivelAcceso(1).build();
        };
    }

    private AuthResponseDTO construirRespuesta(Usuario usuario) {
        Rol rol = resolverRol(usuario.getRol());
        Boolean esInvitado = usuario instanceof Comensal comensal ? comensal.getEsInvitado() : false;
        String token = jwtTokenProvider.generarToken(usuario.getId(), rol, null, esInvitado);
        return AuthResponseDTO.builder()
                .token(token)
                .expiresIn(jwtConfig.getExpiration())
                .userId(usuario.getId())
                .rol(rol)
                .nombre(usuario.getNombre())
                .build();
    }

    private Rol resolverRol(Rol rol) {
        return rol != null ? rol : Rol.COMENSAL;
    }

    private Rol resolverRol(Rol rol, Rol fallback) {
        return rol != null ? rol : resolverRol(fallback);
    }
}
