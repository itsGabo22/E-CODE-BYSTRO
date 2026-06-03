package com.ecodebystro.domain.model.pedido;

import com.ecodebystro.domain.enums.OrderStatus;
import com.ecodebystro.domain.model.pago.Pago;
import com.ecodebystro.domain.model.usuario.Comensal;
import com.ecodebystro.domain.order.state.OrderState;
import com.ecodebystro.domain.order.state.OrderStateFactory;
import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import lombok.ToString;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Slf4j
@Entity
@Table(name = "pedidos")
public class Pedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "id_mesa", nullable = false, length = 40)
    private String idMesa;

    @Column(name = "fecha_creacion", nullable = false)
    private OffsetDateTime fechaCreacion;

    @Column(nullable = false)
    private Double total;

    @Column(name = "es_temporal", nullable = false)
    private Boolean esTemporalBoolean;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private OrderStatus estado;

    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "comensal_id", nullable = false)
    private Comensal comensal;

    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @Builder.Default
    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DetallePedido> detalles = new ArrayList<>();

    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @OneToOne(mappedBy = "pedido", fetch = FetchType.LAZY)
    private Pago pago;

    /**
     * Suma los subtotales de los detalles y actualiza el total del pedido.
     *
     * @return total calculado
     */
    public Double calcularTotal() {
        total = detalles.stream()
                .map(DetallePedido::getSubtotal)
                .filter(valor -> valor != null)
                .reduce(0.0, Double::sum);
        return total;
    }

    /**
     * Agrega un detalle manteniendo sincronizada la relacion bidireccional.
     *
     * @param detalle detalle a agregar
     */
    public void agregarDetalle(DetallePedido detalle) {
        detalles.add(detalle);
        detalle.setPedido(this);
        calcularTotal();
    }

    /**
     * Remueve un detalle manteniendo sincronizada la relacion bidireccional.
     *
     * @param detalle detalle a remover
     */
    public void removerDetalle(DetallePedido detalle) {
        detalles.remove(detalle);
        detalle.setPedido(null);
        calcularTotal();
    }

    /**
     * Asocia un pago al pedido manteniendo la relacion bidireccional.
     *
     * @param pago pago asociado
     */
    public void asignarPago(Pago pago) {
        this.pago = pago;
        if (pago != null) {
            pago.setPedido(this);
        }
    }

    /**
     * Actualiza el estado persistido a partir de un objeto de estado.
     * Registra la transición para trazabilidad antes de aplicarla.
     *
     * @param nuevoEstado estado destino
     */
    public void transicionarEstado(OrderState nuevoEstado) {
        registrarTransicion(nuevoEstado);
        this.estado = nuevoEstado.getStatus();
    }

    /**
     * Obtiene el objeto State correspondiente al enum persistido.
     *
     * @return objeto de estado actual
     */
    public OrderState getStateObject() {
        return OrderStateFactory.fromStatus(estado);
    }

    /**
     * Registra en log la transición de estado para trazabilidad.
     * La validación de negocio es responsabilidad exclusiva del State Pattern.
     *
     * @param nuevoEstado estado destino
     */
    private void registrarTransicion(OrderState nuevoEstado) {
        log.debug(
                "Pedido {} transicionando de {} a {}",
                id,
                estado,
                nuevoEstado == null ? null : nuevoEstado.getStatus()
        );
    }

    @PrePersist
    void prePersist() {
        if (fechaCreacion == null) {
            fechaCreacion = OffsetDateTime.now();
        }
        if (estado == null) {
            estado = OrderStatus.PENDING_PAYMENT;
        }
        if (esTemporalBoolean == null) {
            esTemporalBoolean = true;
        }
        calcularTotal();
    }

    @PreUpdate
    void preUpdate() {
        calcularTotal();
    }
}
