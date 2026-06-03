package com.ecodebystro.domain.model.notificacion;

import com.ecodebystro.domain.enums.TipoSolicitud;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "notificaciones_mesa")
public class NotificacionMesa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "id_mesa", nullable = false, length = 40)
    private String idMesa;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_solicitud", nullable = false, length = 40)
    private TipoSolicitud tipoSolicitud;

    @Column(name = "fecha_solicitud", nullable = false)
    private OffsetDateTime fechaSolicitud;

    @Column(nullable = false)
    private Boolean atendida;

    @Column(name = "requires_limpieza", nullable = false)
    private Boolean requiresLimpieza;

    @PrePersist
    void prePersist() {
        if (fechaSolicitud == null) {
            fechaSolicitud = OffsetDateTime.now();
        }
        if (atendida == null) {
            atendida = false;
        }
        if (requiresLimpieza == null) {
            requiresLimpieza = TipoSolicitud.LIMPIEZA.equals(tipoSolicitud);
        }
    }
}
