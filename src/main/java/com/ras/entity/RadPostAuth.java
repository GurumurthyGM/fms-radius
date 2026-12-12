package com.ras.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

import java.time.LocalDateTime;

/**
 * Read-only view of {@code radpostauth}: one row per Access-Accept or
 * Access-Reject, written by the sql module in the post-auth section.
 * The {@code pass} column is deliberately not mapped: it may contain
 * submitted passwords on servers that do not strip them before logging.
 */
@Entity
@Immutable
@Table(name = "radpostauth")
public class RadPostAuth {

    @Id
    @Column(name = "id")
    private Long id;

    @Column(name = "username")
    private String username;

    /** {@code Access-Accept} or {@code Access-Reject}. */
    @Column(name = "reply")
    private String reply;

    @Column(name = "authdate")
    private LocalDateTime authdate;

    @Column(name = "class")
    private String radiusClass;

    protected RadPostAuth() {
        // for JPA
    }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getReply() { return reply; }
    public LocalDateTime getAuthdate() { return authdate; }
    public String getRadiusClass() { return radiusClass; }

    public boolean isAccepted() {
        return "Access-Accept".equals(reply);
    }
}
