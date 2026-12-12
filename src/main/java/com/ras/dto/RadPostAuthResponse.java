package com.ras.dto;

import com.ras.entity.RadPostAuth;

import java.time.LocalDateTime;

public record RadPostAuthResponse(Long id, String username, String reply, LocalDateTime authdate, String radiusClass) {

    public static RadPostAuthResponse from(RadPostAuth p) {
        return new RadPostAuthResponse(p.getId(), p.getUsername(), p.getReply(), p.getAuthdate(), p.getRadiusClass());
    }
}
