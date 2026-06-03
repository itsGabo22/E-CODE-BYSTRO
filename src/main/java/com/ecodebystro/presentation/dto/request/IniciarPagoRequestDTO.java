package com.ecodebystro.presentation.dto.request;

import com.ecodebystro.domain.enums.MetodoPago;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO para iniciar un proceso de pago.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IniciarPagoRequestDTO {

    @NotNull
    private Long pedidoId;

    @NotNull
    private MetodoPago metodo;
}
