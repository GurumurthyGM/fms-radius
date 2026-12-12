package com.ras.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** A radgroupcheck or radgroupreply row. */
public record GroupAttributeRequest(
        @Schema(example = "staff") @NotBlank @Pattern(regexp = ValidationPatterns.GROUPNAME) String groupname,
        @Schema(example = "Tunnel-Private-Group-Id") @NotBlank @Pattern(regexp = ValidationPatterns.ATTRIBUTE) String attribute,
        @Schema(example = "=", description = "RADIUS operator") @NotBlank @Pattern(regexp = ValidationPatterns.OPERATOR) String op,
        @Schema(example = "120") @Size(max = 253) String value) {
}
