package com.ecodebystro.domain.exception;

public class UnauthorizedStateTransitionException extends DominioException {

    public UnauthorizedStateTransitionException(String message) {
        super(message);
    }
}
