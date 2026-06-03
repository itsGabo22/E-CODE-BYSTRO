package com.ecodebystro.presentation.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DetallePedidoDTO implements Serializable {

    @NotNull
    private Long productoId;

    private String nombreProducto;

    @NotNull
    @Min(1)
    private Integer cantidad;

    private String instruccionesEspeciales;

    private Double precioUnitario;

    private Double subtotal;
}
