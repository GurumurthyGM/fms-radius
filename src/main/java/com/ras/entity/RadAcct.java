package com.ras.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

import java.time.LocalDateTime;

/**
 * Read-only view of {@code radacct}. Written exclusively by FreeRADIUS's
 * accounting queries; the application only reads it, hence {@link Immutable}.
 *
 * <p>A row with {@code acctstoptime IS NULL} is an open (online) session.</p>
 */
@Entity
@Immutable
@Table(name = "radacct")
public class RadAcct {

    @Id
    @Column(name = "radacctid")
    private Long radacctid;

    @Column(name = "acctsessionid")
    private String acctsessionid;

    @Column(name = "acctuniqueid")
    private String acctuniqueid;

    @Column(name = "username")
    private String username;

    @Column(name = "realm")
    private String realm;

    @Column(name = "nasipaddress")
    private String nasipaddress;

    @Column(name = "nasportid")
    private String nasportid;

    @Column(name = "nasporttype")
    private String nasporttype;

    @Column(name = "acctstarttime")
    private LocalDateTime acctstarttime;

    @Column(name = "acctupdatetime")
    private LocalDateTime acctupdatetime;

    @Column(name = "acctstoptime")
    private LocalDateTime acctstoptime;

    @Column(name = "acctinterval")
    private Integer acctinterval;

    @Column(name = "acctsessiontime")
    private Long acctsessiontime;

    @Column(name = "acctauthentic")
    private String acctauthentic;

    @Column(name = "connectinfo_start")
    private String connectinfoStart;

    @Column(name = "connectinfo_stop")
    private String connectinfoStop;

    @Column(name = "acctinputoctets")
    private Long acctinputoctets;

    @Column(name = "acctoutputoctets")
    private Long acctoutputoctets;

    @Column(name = "calledstationid")
    private String calledstationid;

    @Column(name = "callingstationid")
    private String callingstationid;

    @Column(name = "acctterminatecause")
    private String acctterminatecause;

    @Column(name = "servicetype")
    private String servicetype;

    @Column(name = "framedprotocol")
    private String framedprotocol;

    @Column(name = "framedipaddress")
    private String framedipaddress;

    @Column(name = "framedipv6address")
    private String framedipv6address;

    @Column(name = "framedipv6prefix")
    private String framedipv6prefix;

    @Column(name = "framedinterfaceid")
    private String framedinterfaceid;

    @Column(name = "delegatedipv6prefix")
    private String delegatedipv6prefix;

    @Column(name = "class")
    private String radiusClass;

    protected RadAcct() {
        // for JPA
    }

    public Long getRadacctid() { return radacctid; }
    public String getAcctsessionid() { return acctsessionid; }
    public String getAcctuniqueid() { return acctuniqueid; }
    public String getUsername() { return username; }
    public String getRealm() { return realm; }
    public String getNasipaddress() { return nasipaddress; }
    public String getNasportid() { return nasportid; }
    public String getNasporttype() { return nasporttype; }
    public LocalDateTime getAcctstarttime() { return acctstarttime; }
    public LocalDateTime getAcctupdatetime() { return acctupdatetime; }
    public LocalDateTime getAcctstoptime() { return acctstoptime; }
    public Integer getAcctinterval() { return acctinterval; }
    public Long getAcctsessiontime() { return acctsessiontime; }
    public String getAcctauthentic() { return acctauthentic; }
    public String getConnectinfoStart() { return connectinfoStart; }
    public String getConnectinfoStop() { return connectinfoStop; }
    public Long getAcctinputoctets() { return acctinputoctets; }
    public Long getAcctoutputoctets() { return acctoutputoctets; }
    public String getCalledstationid() { return calledstationid; }
    public String getCallingstationid() { return callingstationid; }
    public String getAcctterminatecause() { return acctterminatecause; }
    public String getServicetype() { return servicetype; }
    public String getFramedprotocol() { return framedprotocol; }
    public String getFramedipaddress() { return framedipaddress; }
    public String getFramedipv6address() { return framedipv6address; }
    public String getFramedipv6prefix() { return framedipv6prefix; }
    public String getFramedinterfaceid() { return framedinterfaceid; }
    public String getDelegatedipv6prefix() { return delegatedipv6prefix; }
    public String getRadiusClass() { return radiusClass; }

    /** True while the session has not received an Accounting-Stop. */
    public boolean isOnline() {
        return acctstoptime == null;
    }
}
