package com.ras.entity;

import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;

/**
 * Columns shared by the four FreeRADIUS attribute tables
 * (radcheck, radreply, radgroupcheck, radgroupreply):
 * {@code id, attribute, op, value}. Subclasses add the owner column
 * ({@code username} or {@code groupname}).
 *
 * <p>FreeRADIUS reads rows {@code ORDER BY id}, so insertion order matters
 * when several rows use the same attribute with {@code +=}.</p>
 */
@MappedSuperclass
public abstract class AbstractAttributeRow {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    /** Dictionary attribute name, e.g. {@code Crypt-Password} or {@code Framed-IP-Address}. */
    @Column(name = "attribute", length = 64, nullable = false)
    private String attribute;

    @Column(name = "op", length = 2, nullable = false, columnDefinition = "char(2)")
    private RadiusOperator op;

    @Column(name = "value", length = 253, nullable = false)
    private String value;

    public Long getId() {
        return id;
    }

    public String getAttribute() {
        return attribute;
    }

    public void setAttribute(String attribute) {
        this.attribute = attribute;
    }

    public RadiusOperator getOp() {
        return op;
    }

    public void setOp(RadiusOperator op) {
        this.op = op;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }
}
