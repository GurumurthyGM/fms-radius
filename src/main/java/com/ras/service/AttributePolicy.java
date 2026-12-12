package com.ras.service;

import com.ras.config.RasProperties;
import com.ras.entity.RadiusOperator;
import com.ras.exception.InvalidRadiusDataException;
import org.springframework.stereotype.Component;

/**
 * Guards that keep the RADIUS tables consistent with the security model.
 */
@Component
public class AttributePolicy {

    private final boolean allowCleartext;

    public AttributePolicy(RasProperties properties) {
        this.allowCleartext = properties.radius().allowCleartext();
    }

    /** Parses and validates an operator symbol. */
    public RadiusOperator operator(String symbol) {
        try {
            return RadiusOperator.fromSymbol(symbol);
        } catch (IllegalArgumentException e) {
            throw new InvalidRadiusDataException("op", e.getMessage());
        }
    }

    /**
     * Check-table rules:
     * <ul>
     *   <li>No cleartext passwords (unless explicitly allowed for a migration).</li>
     *   <li>Password attributes must use {@code :=}. With {@code ==} FreeRADIUS
     *       would compare the stored hash against the request's attribute of the
     *       same name, which never exists, so the user could never log in.</li>
     * </ul>
     */
    public void validateCheck(String attribute, RadiusOperator op) {
        if (RadiusAttributes.isCleartextPassword(attribute) && !allowCleartext) {
            throw new InvalidRadiusDataException("attribute",
                    attribute + " stores the password in cleartext. Use the user password endpoint, which hashes it.");
        }
        if (RadiusAttributes.isPasswordAttribute(attribute) && op != RadiusOperator.SET) {
            throw new InvalidRadiusDataException("op", "Password attributes must use the ':=' operator");
        }
    }

    /**
     * Reply-table rule: a password attribute in a reply table would be sent to
     * the NAS in the Access-Accept, leaking the hash. Never allowed.
     */
    public void validateReply(String attribute) {
        if (RadiusAttributes.isPasswordAttribute(attribute)) {
            throw new InvalidRadiusDataException("attribute",
                    "Password attributes belong in check tables; in a reply table they would be sent to the NAS");
        }
    }

    /** Group check rows: same rules as user check rows, and groups should never carry passwords. */
    public void validateGroupCheck(String attribute, RadiusOperator op) {
        if (RadiusAttributes.isPasswordAttribute(attribute)) {
            throw new InvalidRadiusDataException("attribute", "Passwords are per user; they cannot be set on a group");
        }
    }
}
