package com.ecodebystro.presentation.dto.response;

import com.ecodebystro.domain.enums.OrderStatus;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ActividadResponseDTO {

    private Map<OrderStatus, Long> pedidosActivosPorEstado;
}
