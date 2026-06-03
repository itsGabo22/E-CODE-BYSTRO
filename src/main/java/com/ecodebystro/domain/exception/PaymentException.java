package com.ecodebystro.domain.exception;

/**
 * Excepcion lanzada cuando un pago no puede ser procesado.
 */
public class PaymentException extends DominioException {

    public PaymentException(String message) {
        super(message);
    }
}
