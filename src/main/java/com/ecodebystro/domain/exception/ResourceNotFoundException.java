package com.ecodebystro.domain.exception;

/**
 * Excepcion lanzada cuando un recurso solicitado no existe en el sistema.
 */
public class ResourceNotFoundException extends DominioException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
