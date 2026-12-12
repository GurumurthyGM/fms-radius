package com.ras.dto;

import java.time.LocalDateTime;

/**
 * Optional filters for radpostauth queries; any null field is ignored.
 *
 * @param reply {@code Access-Accept} or {@code Access-Reject}
 */
public record PostAuthFilter(String username, String reply, LocalDateTime from, LocalDateTime to) {
}
