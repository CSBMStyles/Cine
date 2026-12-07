package com.unicine.exception;

/**
 * Parametro de paginacion u ordenamiento invalido. Se traduce a 400.
 */
public class InvalidPaginationException extends RuntimeException {

    private final String field;

    public InvalidPaginationException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
