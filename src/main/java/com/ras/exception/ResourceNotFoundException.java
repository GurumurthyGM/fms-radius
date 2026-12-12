package com.ras.exception;

/** The requested row does not exist. Mapped to HTTP 404 / the 404 page. */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String resource, Object id) {
        super(resource + " '" + id + "' not found");
    }
}
