package com.ras.service;

import org.apache.commons.codec.digest.Sha2Crypt;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Verifies the stored formats are exactly what FreeRADIUS's rlm_pap /
 * rlm_mschap expect, using published test vectors where they exist.
 */
class RadiusPasswordHasherTest {

    private final RadiusPasswordHasher hasher = new RadiusPasswordHasher(5000);

    @Test
    void md4MatchesRfc1320Vectors() {
        assertThat(hex(Md4.digest(new byte[0]))).isEqualTo("31d6cfe0d16ae931b73c59d7e0c089c0");
        assertThat(hex(Md4.digest("abc".getBytes(StandardCharsets.US_ASCII))))
                .isEqualTo("a448017aaf21d8525fc10ae87aa6729d");
        assertThat(hex(Md4.digest("message digest".getBytes(StandardCharsets.US_ASCII))))
                .isEqualTo("d9130a8164549fe818874806e1c7014b");
        assertThat(hex(Md4.digest(
                "12345678901234567890123456789012345678901234567890123456789012345678901234567890"
                        .getBytes(StandardCharsets.US_ASCII))))
                .isEqualTo("e33b4ddc9c38f2199c3e7b164fcc0536");
    }

    @Test
    void ntPasswordMatchesKnownHash() {
        var hashed = hasher.hash("password", PasswordScheme.NT_PASSWORD);
        assertThat(hashed.attribute()).isEqualTo("NT-Password");
        // Well-known NT hash of "password".
        assertThat(hashed.value()).isEqualTo("8846F7EAEE8FB117AD06BDD830B7586C");
    }

    @Test
    void ssha2512IsDigestFollowedBySaltInBase64() throws Exception {
        var hashed = hasher.hash("s3cret!", PasswordScheme.SSHA2_512);
        assertThat(hashed.attribute()).isEqualTo("SSHA2-512-Password");

        byte[] raw = Base64.getDecoder().decode(hashed.value());
        assertThat(raw).hasSize(64 + 16);
        byte[] digest = Arrays.copyOfRange(raw, 0, 64);
        byte[] salt = Arrays.copyOfRange(raw, 64, raw.length);

        // Re-derive exactly as rlm_pap does: SHA-512(password || salt).
        MessageDigest md = MessageDigest.getInstance("SHA-512");
        md.update("s3cret!".getBytes(StandardCharsets.UTF_8));
        md.update(salt);
        assertThat(md.digest()).isEqualTo(digest);
        // And fits in radcheck.value VARCHAR(253).
        assertThat(hashed.value().length()).isLessThanOrEqualTo(253);
    }

    @Test
    void ssha2256HasThirtyTwoByteDigest() {
        var hashed = hasher.hash("s3cret!", PasswordScheme.SSHA2_256);
        assertThat(hashed.attribute()).isEqualTo("SSHA2-256-Password");
        assertThat(Base64.getDecoder().decode(hashed.value())).hasSize(32 + 16);
    }

    @Test
    void saltsAreRandom() {
        assertThat(hasher.hash("same", PasswordScheme.SSHA2_512).value())
                .isNotEqualTo(hasher.hash("same", PasswordScheme.SSHA2_512).value());
        assertThat(hasher.hash("same", PasswordScheme.SHA512_CRYPT).value())
                .isNotEqualTo(hasher.hash("same", PasswordScheme.SHA512_CRYPT).value());
    }

    @Test
    void sha512CryptIsGlibcCompatible() {
        var hashed = hasher.hash("s3cret!", PasswordScheme.SHA512_CRYPT);
        assertThat(hashed.attribute()).isEqualTo("Crypt-Password");
        assertThat(hashed.value()).matches("^\\$6\\$rounds=5000\\$[./0-9A-Za-z]{16}\\$[./0-9A-Za-z]{86}$");

        // crypt(3) semantics: hashing again with the stored value as salt reproduces it.
        assertThat(Sha2Crypt.sha512Crypt("s3cret!".getBytes(StandardCharsets.UTF_8), hashed.value()))
                .isEqualTo(hashed.value());
        assertThat(Sha2Crypt.sha512Crypt("wrong".getBytes(StandardCharsets.UTF_8), hashed.value()))
                .isNotEqualTo(hashed.value());
    }

    @Test
    void sha512CryptMatchesGlibcReferenceVector() {
        // Test vector from Ulrich Drepper's SHA-crypt specification.
        assertThat(Sha2Crypt.sha512Crypt("Hello world!".getBytes(StandardCharsets.UTF_8), "$6$saltstring"))
                .isEqualTo("$6$saltstring$svn8UoSVapNtMuq1ukKS4tPQd8iKwSMHWjl/O817G3uBnIFNjnQJu"
                        + "esI68u4OTLiBFdcbYEdFCoEOfaS35inz1");
    }

    @Test
    void rejectsEmptyPassword() {
        assertThatThrownBy(() -> hasher.hash("", PasswordScheme.SSHA2_512))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private static String hex(byte[] bytes) {
        return HexFormat.of().formatHex(bytes);
    }
}
