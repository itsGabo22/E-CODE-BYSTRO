package com.ecodebystro.presentation.dto.request;

import com.ecodebystro.domain.enums.TipoSolicitud;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SolicitarAsistenciaRequestDTO {

    @NotBlank
    @Size(max = 40)
    private String mesaId;

    @NotNull
    private TipoSolicitud tipo;

    @NotNull
    private Long comensalId;
}
