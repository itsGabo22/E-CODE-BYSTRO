package com.ecodebystro.application.mapper;

import com.ecodebystro.domain.model.pedido.DetallePedido;
import com.ecodebystro.domain.model.pedido.Pedido;
import com.ecodebystro.presentation.dto.response.DetallePedidoResponseDTO;
import com.ecodebystro.presentation.dto.response.PedidoResponseDTO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface PedidoMapper {

    /**
     * Convierte pedido a DTO de respuesta.
     *
     * @param pedido pedido origen
     * @return DTO de pedido
     */
    @Mapping(target = "comensalId", source = "comensal.id")
    @Mapping(target = "comensalNombre", source = "comensal.nombre")
    PedidoResponseDTO toResponseDTO(Pedido pedido);

    /**
     * Convierte detalle a DTO de respuesta.
     *
     * @param detalle detalle origen
     * @return DTO de detalle
     */
    @Mapping(target = "productoId", source = "producto.id")
    @Mapping(target = "productoNombre", source = "producto.nombre")
    DetallePedidoResponseDTO detalleToResponseDTO(DetallePedido detalle);
}
