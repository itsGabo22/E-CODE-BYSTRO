package com.ecodebystro.domain.payment.strategy;

/**
 * Resultado del procesamiento de un pago.
 *
 * @param exitoso indica si el procesamiento inicial fue exitoso
 * @param transaccionId identificador de la transaccion en la pasarela o sistema
 * @param estado estado retornado por la pasarela (e.g. PENDING, APPROVED, DECLINED)
 * @param urlRedireccion URL para redirigir al comensal si aplica
 * @param mensajeError detalle del error en caso de fallo
 */
public record PaymentResult(
    boolean exitoso,
    String transaccionId,
    String estado,
    String urlRedireccion,
    String mensajeError
) {}
