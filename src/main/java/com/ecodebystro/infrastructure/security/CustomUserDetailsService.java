package com.ecodebystro.infrastructure.security;

import com.ecodebystro.domain.model.usuario.Usuario;
import com.ecodebystro.domain.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;

    /**
     * Carga un usuario por email para autenticacion tradicional.
     *
     * @param username email del usuario
     * @return detalles de seguridad del usuario
     */
    @Override
    public UserDetails loadUserByUsername(String username) {
        return usuarioRepository.findByEmail(username)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));
    }

    /**
     * Carga un usuario por id desde el subject del JWT.
     *
     * @param userId identificador del usuario
     * @return detalles de seguridad del usuario
     */
    public UserDetails loadUserById(Long userId) {
        return usuarioRepository.findById(userId)
                .map(Usuario.class::cast)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));
    }
}
