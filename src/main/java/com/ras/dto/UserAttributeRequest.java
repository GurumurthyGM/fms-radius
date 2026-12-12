package com.ras.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** A radcheck or radreply row. */
public record UserAttributeRequest(
        @Schema(example = "alice") @NotBlank @Pattern(regexp = ValidationPatterns.USERNAME) String username,
        @Schema(example = "Framed-IP-Address") @NotBlank @Pattern(regexp = ValidationPatterns.ATTRIBUTE) String attribute,
        @Schema(example = ":=", description = "RADIUS operator") @NotBlank @Pattern(regexp = ValidationPatterns.OPERATOR) String op,
        @Schema(example = "10.20.0.15") @Size(max = 253) String value) {
}
