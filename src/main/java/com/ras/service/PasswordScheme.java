package com.ras.service;

/**
 * How a RADIUS user's password is stored in radcheck, and which
 * FreeRADIUS authentication methods can verify it.
 *
 * <p>FreeRADIUS never stores or needs the cleartext: rlm_pap re-hashes the
 * password from the Access-Request with the salt found in the stored value
 * and compares. Challenge/response protocols are the exception: they can
 * only be verified against specific hash types (see {@link #NT_PASSWORD}).</p>
 */
public enum PasswordScheme {

    /**
     * {@code SSHA2-512-Password := base64(SHA-512(password || salt) || salt)}.
     * Salted, verified by rlm_pap via OpenSSL. Fast (one hash), so it keeps
     * authorize latency low under load. Works with PAP and EAP-TTLS/PAP only.
     */
    SSHA2_512("SSHA2-512-Password", false),

    /** {@code SSHA2-256-Password}: same construction with SHA-256. PAP only. */
    SSHA2_256("SSHA2-256-Password", false),

    /**
     * {@code Crypt-Password := $6$rounds=N$salt$hash} (glibc SHA-512 crypt).
     * rlm_pap verifies it through the system crypt(3). Iterated, so it is far
     * more resistant to offline cracking than SSHA2, at a CPU cost per
     * authentication proportional to the rounds. PAP only.
     */
    SHA512_CRYPT("Crypt-Password", false),

    /**
     * {@code NT-Password := hex(MD4(UTF-16LE(password)))}.
     * The only stored form (besides cleartext) that rlm_mschap can use for
     * MS-CHAPv1/v2, which is what PEAP-MSCHAPv2 (Windows/Android/iOS Wi-Fi)
     * needs. rlm_pap also accepts it for PAP. It is unsalted MD4, effectively
     * password-equivalent for MS-CHAP: store it only when MS-CHAP is needed and
     * protect the database accordingly.
     */
    NT_PASSWORD("NT-Password", true);

    private final String attribute;
    private final boolean mschapCompatible;

    PasswordScheme(String attribute, boolean mschapCompatible) {
        this.attribute = attribute;
        this.mschapCompatible = mschapCompatible;
    }

    /** The radcheck attribute name FreeRADIUS expects for this hash. */
    public String attribute() {
        return attribute;
    }

    public boolean mschapCompatible() {
        return mschapCompatible;
    }
}
