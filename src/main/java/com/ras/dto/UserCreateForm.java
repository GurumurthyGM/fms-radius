package com.ras.dto;

import com.ras.service.PasswordScheme;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/** Form-backing bean for "New RADIUS user". */
public class UserCreateForm {

    @NotBlank
    @Pattern(regexp = ValidationPatterns.USERNAME, message = "letters, digits and . _ @ + : - only (max 64)")
    private String username;

    @NotBlank
    @Size(min = 8, max = 128)
    private String password;

    private String confirmPassword;

    private PasswordScheme scheme = PasswordScheme.SSHA2_512;

    private boolean ntHash;

    /** Existing groups picked from the multi-select, in priority order. */
    private List<String> groups = new ArrayList<>();

    /** Comma-separated new group names. */
    @Pattern(regexp = "^$|^[A-Za-z0-9._+:\\-]{1,64}(\\s*,\\s*[A-Za-z0-9._+:\\-]{1,64})*$",
            message = "comma-separated group names")
    private String newGroups;

    @AssertTrue(message = "passwords do not match")
    public boolean isPasswordConfirmed() {
        return Objects.equals(password, confirmPassword);
    }

    public RadiusUserCreateRequest toRequest() {
        List<String> all = new ArrayList<>(groups == null ? List.of() : groups);
        if (newGroups != null && !newGroups.isBlank()) {
            Arrays.stream(newGroups.split(",")).map(String::trim).filter(s -> !s.isEmpty()).forEach(all::add);
        }
        return new RadiusUserCreateRequest(username, password, scheme, ntHash, all);
    }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getConfirmPassword() { return confirmPassword; }
    public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }
    public PasswordScheme getScheme() { return scheme; }
    public void setScheme(PasswordScheme scheme) { this.scheme = scheme; }
    public boolean isNtHash() { return ntHash; }
    public void setNtHash(boolean ntHash) { this.ntHash = ntHash; }
    public List<String> getGroups() { return groups; }
    public void setGroups(List<String> groups) { this.groups = groups; }
    public String getNewGroups() { return newGroups; }
    public void setNewGroups(String newGroups) { this.newGroups = newGroups; }
}
