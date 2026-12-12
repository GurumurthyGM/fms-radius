package com.ras.dto;

import com.ras.service.PasswordScheme;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Objects;

/** Form-backing bean for the password reset card on the user page. */
public class PasswordForm {

    @NotBlank
    @Size(min = 8, max = 128)
    private String password;

    private String confirmPassword;

    private PasswordScheme scheme = PasswordScheme.SSHA2_512;

    private boolean ntHash;

    @AssertTrue(message = "passwords do not match")
    public boolean isPasswordConfirmed() {
        return Objects.equals(password, confirmPassword);
    }

    public PasswordChangeRequest toRequest() {
        return new PasswordChangeRequest(password, scheme, ntHash);
    }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getConfirmPassword() { return confirmPassword; }
    public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }
    public PasswordScheme getScheme() { return scheme; }
    public void setScheme(PasswordScheme scheme) { this.scheme = scheme; }
    public boolean isNtHash() { return ntHash; }
    public void setNtHash(boolean ntHash) { this.ntHash = ntHash; }
}
