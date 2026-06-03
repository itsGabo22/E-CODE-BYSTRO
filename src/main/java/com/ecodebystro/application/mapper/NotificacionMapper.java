package com.ecodebystro.application.mapper;

import com.ecodebystro.domain.model.notificacion.NotificacionMesa;
import com.ecodebystro.presentation.dto.response.NotificacionResponseDTO;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface NotificacionMapper {

    /**
     * Convierte notificacion a DTO.
     *
     * @param notificacion entidad origen
     * @return DTO de notificacion
     */
    NotificacionResponseDTO toResponseDTO(NotificacionMesa notificacion);
}
