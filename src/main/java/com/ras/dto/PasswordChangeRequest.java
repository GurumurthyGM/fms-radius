package com.ras.dto;

import com.ras.service.PasswordScheme;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Replaces every password attribute of a user with freshly hashed ones. */
public record PasswordChangeRequest(
        @Schema(example = "N3w-Passw0rd!") @NotBlank @Size(min = 8, max = 128) String password,
        @Schema(example = "SHA512_CRYPT") PasswordScheme scheme,
        Boolean ntHash) {
}
