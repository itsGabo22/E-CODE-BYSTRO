package com.ecodebystro.presentation.dto.request;

import com.ecodebystro.domain.enums.OrderStatus;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CambiarEstadoPedidoRequestDTO {

    @NotNull
    private OrderStatus nuevoEstado;

    @NotNull
    private Long staffId;
}
