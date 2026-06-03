package com.ecodebystro.presentation.dto.response;

import com.ecodebystro.domain.enums.OrderStatus;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PedidoResponseDTO {

    private Long id;
    private String idMesa;
    private OffsetDateTime fechaCreacion;
    private Double total;
    private Boolean esTemporalBoolean;
    private OrderStatus estado;
    private Long comensalId;
    private String comensalNombre;
    private List<DetallePedidoResponseDTO> detalles;
}
