package com.ecodebystro.presentation.dto.response;

import com.ecodebystro.domain.enums.MetodoPago;
import java.time.OffsetDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PagoResponseDTO {

    private Long id;
    private Double monto;
    private OffsetDateTime fechaTransaccion;
    private Boolean exitoso;
    private MetodoPago metodo;
    private String transaccionExternaId;
    private Long pedidoId;
    private Long cajeroId;
    private String urlRedireccion;
}
