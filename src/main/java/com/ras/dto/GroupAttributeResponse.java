package com.ras.dto;

import java.io.Serializable;

public record GroupAttributeResponse(Long id, String groupname, String attribute, String op, String value)
        implements Serializable {
}
