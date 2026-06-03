package com.ecodebystro.util;

/**
 * Constantes compartidas de la aplicacion.
 */
public final class Constants {

    public static final String ROLE_PREFIX = "ROLE_";
    public static final String BEARER_PREFIX = "Bearer ";
    public static final String AUTHORIZATION_HEADER = "Authorization";
    public static final String CART_KEY_PREFIX = "cart:";
    public static final String COOLDOWN_MESA_KEY_PREFIX = "cooldown:mesa:";
    public static final long CART_TTL_SECONDS = 3600L;
    public static final long COOLDOWN_MESA_TTL_SECONDS = 120L;

    private Constants() {
    }
}
