package com.ras.service;

import java.util.Locale;
import java.util.Set;

/**
 * Knowledge about well-known FreeRADIUS attributes used to protect the data.
 */
public final class RadiusAttributes {

    /** Shown instead of any stored password value. */
    public static final String MASK = "********";

    /** Cleartext forms. Storing these defeats the purpose of hashing. */
    private static final Set<String> CLEARTEXT = Set.of("cleartext-password", "user-password");

    /** Every attribute rlm_pap / rlm_mschap treat as a "known good" password. */
    private static final Set<String> PASSWORD_ATTRIBUTES = Set.of(
            "cleartext-password", "user-password", "crypt-password", "nt-password", "lm-password",
            "md5-password", "smd5-password", "sha-password", "ssha-password", "sha1-password", "ssha1-password",
            "sha2-password", "sha2-224-password", "sha2-256-password", "sha2-384-password", "sha2-512-password",
            "ssha2-224-password", "ssha2-256-password", "ssha2-384-password", "ssha2-512-password",
            "sha3-password", "ssha3-password", "pbkdf2-password", "password-with-header", "ns-mta-md5-password");

    private RadiusAttributes() {
    }

    public static boolean isPasswordAttribute(String attribute) {
        return attribute != null && PASSWORD_ATTRIBUTES.contains(attribute.toLowerCase(Locale.ROOT));
    }

    public static boolean isCleartextPassword(String attribute) {
        return attribute != null && CLEARTEXT.contains(attribute.toLowerCase(Locale.ROOT));
    }

    /** Names of all password attributes, in the exact case FreeRADIUS dictionaries use, for bulk deletes. */
    public static Set<String> passwordAttributeNames() {
        return Set.of("Cleartext-Password", "User-Password", "Crypt-Password", "NT-Password", "LM-Password",
                "MD5-Password", "SMD5-Password", "SHA-Password", "SSHA-Password", "SHA1-Password", "SSHA1-Password",
                "SHA2-Password", "SHA2-224-Password", "SHA2-256-Password", "SHA2-384-Password", "SHA2-512-Password",
                "SSHA2-224-Password", "SSHA2-256-Password", "SSHA2-384-Password", "SSHA2-512-Password",
                "SHA3-Password", "SSHA3-Password", "PBKDF2-Password", "Password-With-Header", "NS-MTA-MD5-Password");
    }

    public static String maskIfPassword(String attribute, String value) {
        return isPasswordAttribute(attribute) ? MASK : value;
    }
}
