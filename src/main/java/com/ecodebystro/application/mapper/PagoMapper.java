package com.ecodebystro.application.mapper;

import com.ecodebystro.domain.model.pago.Pago;
import com.ecodebystro.presentation.dto.response.PagoResponseDTO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface PagoMapper {

    /**
     * Convierte pago a DTO.
     *
     * @param pago pago origen
     * @return DTO de pago
     */
    @Mapping(target = "pedidoId", source = "pedido.id")
    @Mapping(target = "cajeroId", source = "cajero.id")
    @Mapping(target = "urlRedireccion", ignore = true)
    PagoResponseDTO toResponseDTO(Pago pago);
}
