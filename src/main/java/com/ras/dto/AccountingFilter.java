package com.ras.dto;

import java.time.LocalDateTime;

/** Optional filters for radacct queries; any null field is ignored. */
public record AccountingFilter(String username, String nasIp, String framedIp, Boolean onlineOnly,
                               LocalDateTime from, LocalDateTime to) {

    public static AccountingFilter empty() {
        return new AccountingFilter(null, null, null, null, null, null);
    }
}
