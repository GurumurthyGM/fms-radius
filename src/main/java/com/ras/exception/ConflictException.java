package com.ras.exception;

/** The change would create a duplicate (e.g. same NAS IP twice). Mapped to HTTP 409. */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
