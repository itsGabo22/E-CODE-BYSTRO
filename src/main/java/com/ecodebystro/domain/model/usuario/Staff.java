package com.ecodebystro.domain.model.usuario;

import jakarta.persistence.MappedSuperclass;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@MappedSuperclass
public abstract class Staff extends Usuario {
    // TODO revision humana: el prompt pide turno en Usuario y Staff; se mantiene solo el heredado para evitar columna duplicada.
}
