package com.ecodebystro.domain.model.usuario;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import com.ecodebystro.domain.model.pedido.Pedido;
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
@DiscriminatorValue("COMENSAL")
public class Comensal extends Usuario {

    @Column(name = "puntos_loyalty", nullable = false)
    private Integer puntosLoyalty = 0;

    @Column(name = "es_invitado", nullable = false)
    private Boolean esInvitado = true;

    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @lombok.Builder.Default
    @OneToMany(mappedBy = "comensal")
    private List<Pedido> pedidos = new ArrayList<>();

    /**
     * Asocia un pedido al comensal manteniendo la relacion bidireccional.
     *
     * @param pedido pedido a asociar
     */
    public void agregarPedido(Pedido pedido) {
        pedidos.add(pedido);
        pedido.setComensal(this);
    }
}
