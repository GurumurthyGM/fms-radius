package com.ras.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Create/update payload for a NAS client.
 *
 * @param secret required on create; on update, {@code null} or blank keeps the current secret
 */
public record NasRequest(
        @Schema(description = "Client IP, IPv6 address or CIDR network", example = "10.10.0.1")
        @NotBlank @Size(max = 128)
        @Pattern(regexp = "^[0-9A-Fa-f:.]+(/\\d{1,3})?$", message = "must be an IPv4/IPv6 address or CIDR network")
        String nasname,

        @Schema(example = "core-sw-01") @Size(max = 32) String shortname,

        @Schema(description = "checkrad NAS type", example = "cisco") @Size(max = 30) String type,

        @Min(0) @Max(65535) Integer ports,

        @Schema(description = "RADIUS shared secret (write-only, never returned)", example = "s3cr3t-Shared-K3y")
        @Size(min = 8, max = 60, message = "must be between 8 and 60 characters") String secret,

        @Schema(description = "Virtual server; empty = default") @Size(max = 64) String server,

        @Size(max = 50) String community,

        @Size(max = 200) String description) {
}
