package com.ras.exception;

/**
 * The request is syntactically valid but would produce RADIUS data that
 * FreeRADIUS would mishandle or that violates the security policy
 * (cleartext password, password attribute in a reply table...). HTTP 400.
 */
public class InvalidRadiusDataException extends RuntimeException {

    private final String field;

    public InvalidRadiusDataException(String field, String message) {
        super(message);
        this.field = field;
    }

    /** The request field at fault, so forms can show the error next to it. */
    public String getField() {
        return field;
    }
}
