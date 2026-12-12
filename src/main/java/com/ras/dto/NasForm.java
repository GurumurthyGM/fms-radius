package com.ras.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Form-backing bean for the NAS create/edit page. Thymeleaf's th:field
 * needs JavaBean getters/setters, so web forms are mutable classes that
 * convert to the immutable API records.
 */
public class NasForm {

    @NotBlank
    @Size(max = 128)
    @Pattern(regexp = "^[0-9A-Fa-f:.]+(/\\d{1,3})?$", message = "must be an IPv4/IPv6 address or CIDR network")
    private String nasname;

    @Size(max = 32)
    private String shortname;

    @Size(max = 30)
    private String type = "other";

    @Min(0)
    @Max(65535)
    private Integer ports;

    /** Blank on edit = keep the current secret. Required on create (checked by the service). */
    @Pattern(regexp = "^$|^.{8,60}$", message = "must be between 8 and 60 characters")
    private String secret;

    @Size(max = 64)
    private String server;

    @Size(max = 50)
    private String community;

    @Size(max = 200)
    private String description;

    public static NasForm from(NasRequest r) {
        NasForm f = new NasForm();
        f.nasname = r.nasname();
        f.shortname = r.shortname();
        f.type = r.type();
        f.ports = r.ports();
        f.server = r.server();
        f.description = r.description();
        return f;
    }

    public NasRequest toRequest() {
        return new NasRequest(nasname, shortname, type, ports, secret, server, community, description);
    }

    public String getNasname() { return nasname; }
    public void setNasname(String nasname) { this.nasname = nasname; }
    public String getShortname() { return shortname; }
    public void setShortname(String shortname) { this.shortname = shortname; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public Integer getPorts() { return ports; }
    public void setPorts(Integer ports) { this.ports = ports; }
    public String getSecret() { return secret; }
    public void setSecret(String secret) { this.secret = secret; }
    public String getServer() { return server; }
    public void setServer(String server) { this.server = server; }
    public String getCommunity() { return community; }
    public void setCommunity(String community) { this.community = community; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
