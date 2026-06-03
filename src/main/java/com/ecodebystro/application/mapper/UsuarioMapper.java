package com.ecodebystro.application.mapper;

import com.ecodebystro.domain.model.usuario.Administrador;
import com.ecodebystro.domain.model.usuario.Cajero;
import com.ecodebystro.domain.model.usuario.Cocinero;
import com.ecodebystro.domain.model.usuario.Comensal;
import com.ecodebystro.domain.model.usuario.Mesero;
import com.ecodebystro.domain.model.usuario.Usuario;
import com.ecodebystro.presentation.dto.request.RegisterRequestDTO;
import com.ecodebystro.presentation.dto.response.UsuarioResponseDTO;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface UsuarioMapper {

    /**
     * Convierte entidad usuario a DTO publico.
     *
     * @param usuario entidad origen
     * @return DTO de usuario
     */
    UsuarioResponseDTO toDTO(Usuario usuario);

    /**
     * Crea una entidad concreta segun el rol solicitado.
     *
     * @param dto datos de registro
     * @return entidad concreta de usuario
     */
    default Usuario fromDTO(RegisterRequestDTO dto) {
        if (dto == null || dto.getRol() == null) {
            return null;
        }
        Usuario usuario = switch (dto.getRol()) {
            case COMENSAL -> Comensal.builder().puntosLoyalty(0).esInvitado(false).build();
            case COCINERO -> Cocinero.builder().build();
            case MESERO -> Mesero.builder().build();
            case CAJERO -> Cajero.builder().build();
            case ADMIN -> Administrador.builder().nivelAcceso(1).build();
        };
        usuario.setNombre(dto.getNombre());
        usuario.setEmail(dto.getEmail());
        return usuario;
    }
}
