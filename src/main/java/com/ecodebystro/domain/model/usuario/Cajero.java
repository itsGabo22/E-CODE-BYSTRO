package com.ecodebystro.domain.model.usuario;

import com.ecodebystro.domain.model.pago.Pago;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Entity
@DiscriminatorValue("CAJERO")
public class Cajero extends Staff {

    @Column(name = "caja_asignada")
    private Integer cajaAsignada;

    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @lombok.Builder.Default
    @OneToMany(mappedBy = "cajero")
    private List<Pago> pagos = new ArrayList<>();

    /**
     * Asocia un pago confirmado por este cajero.
     *
     * @param pago pago a asociar
     */
    public void agregarPago(Pago pago) {
        pagos.add(pago);
        pago.setCajero(this);
    }
}
