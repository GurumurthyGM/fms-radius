package com.ras.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Maps the FreeRADIUS {@code nas} table: one row per RADIUS client
 * (switch, wireless controller, VPN concentrator, BRAS...).
 *
 * <p>Loaded by rlm_sql at startup when {@code read_clients = yes}.
 * The {@code secret} must be stored in cleartext: RADIUS uses it as an
 * HMAC/MD5 key to authenticate packets and to obfuscate User-Password, so
 * FreeRADIUS needs the original value and it cannot be hashed. Protect it
 * through database grants, TLS to MySQL, and by never returning it from
 * this application's API.</p>
 */
@Entity
@Table(name = "nas")
public class Nas {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Integer id;

    /** Client IP address, IPv6 address or CIDR network (e.g. {@code 10.0.0.0/24}). */
    @Column(name = "nasname", length = 128, nullable = false)
    private String nasname;

    @Column(name = "shortname", length = 32)
    private String shortname;

    /** NAS type used by checkrad for Simultaneous-Use verification ({@code cisco}, {@code other}...). */
    @Column(name = "type", length = 30)
    private String type = "other";

    @Column(name = "ports")
    private Integer ports;

    @Column(name = "secret", length = 60, nullable = false)
    private String secret;

    /** Virtual server for this client; {@code null} means the "default" server. */
    @Column(name = "server", length = 64)
    private String server;

    @Column(name = "community", length = 50)
    private String community;

    @Column(name = "description", length = 200)
    private String description;

    public Integer getId() {
        return id;
    }

    public String getNasname() {
        return nasname;
    }

    public void setNasname(String nasname) {
        this.nasname = nasname;
    }

    public String getShortname() {
        return shortname;
    }

    public void setShortname(String shortname) {
        this.shortname = shortname;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public Integer getPorts() {
        return ports;
    }

    public void setPorts(Integer ports) {
        this.ports = ports;
    }

    public String getSecret() {
        return secret;
    }

    public void setSecret(String secret) {
        this.secret = secret;
    }

    public String getServer() {
        return server;
    }

    public void setServer(String server) {
        this.server = server;
    }

    public String getCommunity() {
        return community;
    }

    public void setCommunity(String community) {
        this.community = community;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
