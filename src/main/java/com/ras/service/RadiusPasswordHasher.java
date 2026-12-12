package com.ras.service;

import com.ras.config.RasProperties;
import org.apache.commons.codec.digest.Sha2Crypt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Produces password values that FreeRADIUS can verify natively, so the
 * cleartext password never reaches the database.
 *
 * <p>Each value is stored in radcheck as
 * {@code (username, <scheme attribute>, ':=', <value>)}. The {@code :=}
 * operator places it in the request's <em>control</em> list as the
 * "known good" password, replacing anything a group might have set.
 * rlm_pap then hashes the password received in the Access-Request with the
 * same algorithm and salt, and compares.</p>
 */
@Component
public class RadiusPasswordHasher {

    /** 16 bytes of salt: well beyond what is needed to defeat precomputed tables. */
    private static final int SSHA_SALT_BYTES = 16;
    private static final int CRYPT_SALT_CHARS = 16;
    private static final char[] CRYPT_SALT_ALPHABET =
            "./0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz".toCharArray();

    private final SecureRandom random = new SecureRandom();
    private final int cryptRounds;

    @Autowired
    public RadiusPasswordHasher(RasProperties properties) {
        this(properties.radius().cryptRounds());
    }

    public RadiusPasswordHasher(int cryptRounds) {
        if (cryptRounds < 1000 || cryptRounds > 999_999_999) {
            throw new IllegalArgumentException("crypt rounds must be between 1000 and 999999999");
        }
        this.cryptRounds = cryptRounds;
    }

    /** An attribute/value pair ready to be stored in radcheck with {@code :=}. */
    public record HashedPassword(String attribute, String value) {
    }

    public HashedPassword hash(String password, PasswordScheme scheme) {
        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException("password must not be empty");
        }
        String value = switch (scheme) {
            case SSHA2_512 -> saltedSha2(password, "SHA-512");
            case SSHA2_256 -> saltedSha2(password, "SHA-256");
            case SHA512_CRYPT -> sha512Crypt(password);
            case NT_PASSWORD -> ntHash(password);
        };
        return new HashedPassword(scheme.attribute(), value);
    }

    /**
     * {@code base64(digest(password || salt) || salt)}: the layout rlm_pap's
     * normalisation expects. It base64-decodes the value, treats the first
     * digest-length bytes as the hash and everything after as the salt.
     */
    String saltedSha2(String password, String algorithm) {
        byte[] salt = new byte[SSHA_SALT_BYTES];
        random.nextBytes(salt);
        try {
            MessageDigest md = MessageDigest.getInstance(algorithm);
            md.update(password.getBytes(StandardCharsets.UTF_8));
            md.update(salt);
            byte[] digest = md.digest();
            byte[] combined = new byte[digest.length + salt.length];
            System.arraycopy(digest, 0, combined, 0, digest.length);
            System.arraycopy(salt, 0, combined, digest.length, salt.length);
            return Base64.getEncoder().encodeToString(combined);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(algorithm + " is mandatory in every JRE", e);
        }
    }

    /**
     * glibc-compatible SHA-512 crypt ({@code $6$}). The explicit
     * {@code rounds=} parameter is understood by crypt(3), which rlm_pap calls
     * for Crypt-Password.
     */
    String sha512Crypt(String password) {
        StringBuilder salt = new StringBuilder("$6$rounds=").append(cryptRounds).append('$');
        for (int i = 0; i < CRYPT_SALT_CHARS; i++) {
            salt.append(CRYPT_SALT_ALPHABET[random.nextInt(CRYPT_SALT_ALPHABET.length)]);
        }
        return Sha2Crypt.sha512Crypt(password.getBytes(StandardCharsets.UTF_8), salt.toString());
    }

    /** NT hash: MD4 over the UTF-16 little-endian password, hex encoded (rlm_mschap/rlm_pap accept hex). */
    String ntHash(String password) {
        return HexFormat.of().withUpperCase().formatHex(Md4.digest(password.getBytes(StandardCharsets.UTF_16LE)));
    }
}
