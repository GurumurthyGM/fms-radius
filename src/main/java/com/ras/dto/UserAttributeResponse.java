package com.ras.dto;

import java.io.Serializable;

/** A radcheck/radreply row. Password hashes are masked (see {@code RadiusAttributes#isPasswordAttribute}). */
public record UserAttributeResponse(Long id, String username, String attribute, String op, String value)
        implements Serializable {
}
