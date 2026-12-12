package com.ras.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * Maps the FreeRADIUS {@code radreply} table.
 * Per-user reply items sent back in Access-Accept, e.g. Framed-IP-Address or Session-Timeout.
 */
@Entity
@Table(name = "radreply")
public class RadReply extends AbstractAttributeRow {

    @Column(name = "username", length = 64, nullable = false)
    private String username;

    protected RadReply() {
        // for JPA
    }

    public RadReply(String username, String attribute, RadiusOperator op, String value) {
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
