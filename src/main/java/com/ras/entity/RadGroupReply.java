package com.ras.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * Maps the FreeRADIUS {@code radgroupreply} table.
 * Group reply items applied to every member, e.g. VLAN tunnel attributes or rate limits.
 */
@Entity
@Table(name = "radgroupreply")
public class RadGroupReply extends AbstractAttributeRow {

    @Column(name = "groupname", length = 64, nullable = false)
    private String groupname;

    protected RadGroupReply() {
        // for JPA
    }

    public RadGroupReply(String groupname, String attribute, RadiusOperator op, String value) {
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
