package com.ecodebystro.presentation.dto.response;

import com.ecodebystro.domain.enums.TipoSolicitud;
import java.time.OffsetDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificacionResponseDTO {

    private Long id;
    private String idMesa;
    private TipoSolicitud tipoSolicitud;
    private OffsetDateTime fechaSolicitud;
    private Boolean atendida;
    private Boolean requiresLimpieza;
}
