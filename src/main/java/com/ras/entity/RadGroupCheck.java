package com.ras.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * Maps the FreeRADIUS {@code radgroupcheck} table.
 * Group check items applied to every member, e.g. Simultaneous-Use or Login-Time.
 */
@Entity
@Table(name = "radgroupcheck")
public class RadGroupCheck extends AbstractAttributeRow {

    @Column(name = "groupname", length = 64, nullable = false)
    private String groupname;

    protected RadGroupCheck() {
        // for JPA
    }

    public RadGroupCheck(String groupname, String attribute, RadiusOperator op, String value) {
        this.groupname = groupname;
        setAttribute(attribute);
        setOp(op);
        setValue(value);
    }

    public String getGroupname() {
        return groupname;
    }

    public void setGroupname(String groupname) {
        this.groupname = groupname;
    }
}
