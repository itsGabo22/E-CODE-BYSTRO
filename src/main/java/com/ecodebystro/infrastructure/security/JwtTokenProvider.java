package com.ecodebystro.infrastructure.security;

import com.ecodebystro.domain.enums.Rol;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import javax.crypto.SecretKey;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JwtTokenProvider {

    private final JwtConfig jwtConfig;

    /**
     * Genera un JWT stateless con los claims requeridos por el sistema.
     *
     * @param userId identificador interno del usuario
     * @param rol rol funcional del usuario
     * @param mesaId mesa asociada al token cuando aplica
     * @param esInvitado indica si el comensal actua como invitado
     * @return token JWT firmado
     */
    public String generarToken(Long userId, Rol rol, Long mesaId, Boolean esInvitado) {
        Date now = new Date();
        Date expiration = new Date(now.getTime() + jwtConfig.getExpiration());
        Rol rolSeguro = rol != null ? rol : Rol.COMENSAL;
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("rol", rolSeguro.name())
                .claim("mesaId", mesaId)
                .claim("esInvitado", esInvitado)
                .issuedAt(now)
                .expiration(expiration)
                .signWith(getSigningKey())
                .compact();
    }

    /**
     * Valida firma y expiracion del token.
     *
     * @param token JWT recibido
     * @return true si el token es valido
     */
    public boolean validarToken(String token) {
        try {
            extraerClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }

    /**
     * Extrae el userId del subject.
     *
     * @param token JWT valido
     * @return userId contenido en el token
     */
    public Long extraerUserId(String token) {
        return Long.valueOf(extraerClaims(token).getSubject());
    }

    /**
     * Extrae el rol del token.
     *
     * @param token JWT valido
     * @return rol del usuario autenticado
     */
    public Rol extraerRol(String token) {
        return Rol.valueOf(extraerClaims(token).get("rol", String.class));
    }

    private Claims extraerClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(jwtConfig.getSecret().getBytes(StandardCharsets.UTF_8));
    }
}
