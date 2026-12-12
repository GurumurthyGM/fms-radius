package com.ras.dto;

import com.ras.entity.Nas;

import java.io.Serializable;

/**
 * NAS client as returned by the API. The shared secret and SNMP community
 * are never included; {@code secretConfigured} only tells whether one is set.
 */
public record NasResponse(Integer id, String nasname, String shortname, String type, Integer ports,
                          boolean secretConfigured, String server, boolean communityConfigured,
                          String description) implements Serializable {

    public static NasResponse from(Nas nas) {
        return new NasResponse(nas.getId(), nas.getNasname(), nas.getShortname(), nas.getType(), nas.getPorts(),
                nas.getSecret() != null && !nas.getSecret().isBlank(), nas.getServer(),
                nas.getCommunity() != null && !nas.getCommunity().isBlank(),
                nas.getDescription());
    }
}
