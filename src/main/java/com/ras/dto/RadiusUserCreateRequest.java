package com.ras.dto;

import com.ras.service.PasswordScheme;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Creates a RADIUS user in one call: hashed password rows in radcheck plus
 * optional group memberships in radusergroup.
 *
 * @param scheme  hash to store; {@code null} uses {@code ras.radius.default-scheme}
 * @param ntHash  also store NT-Password so MS-CHAPv2 / PEAP works; {@code null} uses the configured default
 * @param groups  groups to join, in priority order (first = priority 1)
 */
public record RadiusUserCreateRequest(
        @Schema(example = "alice") @NotBlank @Pattern(regexp = ValidationPatterns.USERNAME) String username,
        @Schema(example = "Corr3ct-Horse-Battery") @NotBlank @Size(min = 8, max = 128) String password,
        @Schema(example = "SSHA2_512") PasswordScheme scheme,
        @Schema(example = "true") Boolean ntHash,
        @Schema(example = "[\"staff\"]") List<@Pattern(regexp = ValidationPatterns.GROUPNAME) String> groups) {
}
