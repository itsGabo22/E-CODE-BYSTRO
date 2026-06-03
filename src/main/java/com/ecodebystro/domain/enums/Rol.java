package com.ecodebystro.domain.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public enum Rol {
    COMENSAL,
    COCINERO,
    MESERO,
    CAJERO,
    ADMIN;

    @JsonCreator
    public static Rol fromJson(String value) {
        if (value == null || value.isBlank()) {
            return COMENSAL;
        }
        return Rol.valueOf(value.trim().toUpperCase());
    }
}
