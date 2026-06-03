package com.ecodebystro.domain.model.pago;

import com.ecodebystro.domain.enums.MetodoPago;
import com.ecodebystro.domain.model.pedido.Pedido;
import com.ecodebystro.domain.model.usuario.Cajero;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "pagos")
public class Pago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Double monto;

    @Column(name = "fecha_transaccion", nullable = false)
    private OffsetDateTime fechaTransaccion;

    @Column(nullable = false)
    private Boolean exitoso;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private MetodoPago metodo;

    @Column(name = "transaccion_externa_id", length = 160)
    private String transaccionExternaId;

    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pedido_id", nullable = false, unique = true)
    private Pedido pedido;

    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "cajero_id")
    private Cajero cajero;

    @PrePersist
    void prePersist() {
        if (fechaTransaccion == null) {
            fechaTransaccion = OffsetDateTime.now();
        }
        if (exitoso == null) {
            exitoso = false;
        }
    }
}
