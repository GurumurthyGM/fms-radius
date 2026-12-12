package com.ras.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** A radusergroup row. Lower priority numbers are evaluated first by FreeRADIUS. */
public record UserGroupRequest(
        @Schema(example = "alice") @NotBlank @Pattern(regexp = ValidationPatterns.USERNAME) String username,
        @Schema(example = "staff") @NotBlank @Pattern(regexp = ValidationPatterns.GROUPNAME) String groupname,
        @Schema(example = "1") @NotNull @Min(0) @Max(1000) Integer priority) {
}
