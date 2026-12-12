package com.ras.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * Maps the FreeRADIUS {@code radcheck} table.
 * Per-user check items: passwords (with `:=`), Simultaneous-Use, Expiration, comparisons against the request.
 */
@Entity
@Table(name = "radcheck")
public class RadCheck extends AbstractAttributeRow {

    @Column(name = "username", length = 64, nullable = false)
    private String username;

    protected RadCheck() {
        // for JPA
    }

    public RadCheck(String username, String attribute, RadiusOperator op, String value) {
        this.username = username;
        setAttribute(attribute);
        setOp(op);
        setValue(value);
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }
}
