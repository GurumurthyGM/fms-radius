package com.ras.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Maps {@code radusergroup}: membership of a user in a group.
 *
 * <p>rlm_sql walks a user's groups in ascending {@code priority}. If a
 * group's radgroupcheck comparisons match, its radgroupreply items are merged
 * into the reply, and then <b>processing stops</b> unless that group's reply
 * contains {@code Fall-Through = Yes}. (Verified against FreeRADIUS 3.2.11:
 * a user in groups A and B gets only A's reply items by default.)</p>
 *
 * <p>When several groups do apply, rows using {@code =} only add an attribute
 * if it is not already present, so the user's own radreply rows and the
 * lowest-priority-number group win.</p>
 */
@Entity
@Table(name = "radusergroup")
public class RadUserGroup {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "username", length = 64, nullable = false)
    private String username;

    @Column(name = "groupname", length = 64, nullable = false)
    private String groupname;

    @Column(name = "priority", nullable = false)
    private int priority;

    protected RadUserGroup() {
        // for JPA
    }

    public RadUserGroup(String username, String groupname, int priority) {
        this.username = username;
        this.groupname = groupname;
        this.priority = priority;
    }

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getGroupname() {
        return groupname;
    }

    public void setGroupname(String groupname) {
        this.groupname = groupname;
    }

    public int getPriority() {
        return priority;
    }

    public void setPriority(int priority) {
        this.priority = priority;
    }
}
