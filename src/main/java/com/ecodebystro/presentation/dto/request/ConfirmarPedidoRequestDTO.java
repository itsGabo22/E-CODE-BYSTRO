package com.ecodebystro.presentation.dto.request;

import com.ecodebystro.domain.enums.MetodoPago;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConfirmarPedidoRequestDTO {

    @NotNull
    private MetodoPago metodo;
}
