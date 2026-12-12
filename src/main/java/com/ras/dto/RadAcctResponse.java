package com.ras.dto;

import com.ras.entity.RadAcct;

import java.time.LocalDateTime;

public record RadAcctResponse(Long radacctid, String acctsessionid, String acctuniqueid, String username,
                              String realm, String nasipaddress, String nasportid, String nasporttype,
                              LocalDateTime acctstarttime, LocalDateTime acctupdatetime, LocalDateTime acctstoptime,
                              Long acctsessiontime, Long acctinputoctets, Long acctoutputoctets,
                              String calledstationid, String callingstationid, String acctterminatecause,
                              String servicetype, String framedipaddress, String framedipv6address,
                              String framedipv6prefix, String delegatedipv6prefix, boolean online) {

    public static RadAcctResponse from(RadAcct a) {
        return new RadAcctResponse(a.getRadacctid(), a.getAcctsessionid(), a.getAcctuniqueid(), a.getUsername(),
                a.getRealm(), a.getNasipaddress(), a.getNasportid(), a.getNasporttype(),
                a.getAcctstarttime(), a.getAcctupdatetime(), a.getAcctstoptime(),
                a.getAcctsessiontime(), a.getAcctinputoctets(), a.getAcctoutputoctets(),
                a.getCalledstationid(), a.getCallingstationid(), a.getAcctterminatecause(),
                a.getServicetype(), a.getFramedipaddress(), a.getFramedipv6address(),
                a.getFramedipv6prefix(), a.getDelegatedipv6prefix(), a.isOnline());
    }
}
