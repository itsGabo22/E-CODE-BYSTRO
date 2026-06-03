package com.ecodebystro.util;

/**
 * Calculadora de fidelidad.
 * Regla de negocio: cada 1.000 COP pagados equivalen a 1 punto de loyalty.
 */
public final class LoyaltyCalculator {

    private LoyaltyCalculator() {
    }

    /**
     * Calcula puntos a partir de un monto en COP.
     *
     * @param montoCOP monto pagado en pesos colombianos
     * @return puntos enteros acumulables
     */
    public static int calcular(Double montoCOP) {
        if (montoCOP == null || montoCOP <= 0) {
            return 0;
        }
        return (int) (montoCOP / 1000.0);
    }

    /**
     * Convierte puntos a su valor equivalente en COP.
     *
     * @param puntos puntos de fidelidad
     * @return valor equivalente en pesos
     */
    public static double puntosToPesos(int puntos) {
        return puntos * 1000.0;
    }
}
