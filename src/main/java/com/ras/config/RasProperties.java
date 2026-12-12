package com.ras.config;

import com.ras.service.PasswordScheme;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Application settings under the {@code ras.*} prefix.
 *
 * @param radius RADIUS data policy
 * @param admin  first-start admin account
 */
@ConfigurationProperties(prefix = "ras")
public record RasProperties(@DefaultValue Radius radius, @DefaultValue Admin admin) {

    /**
     * @param defaultScheme  password hash used when a request does not choose one
     * @param ntHashByDefault also store NT-Password (needed for MS-CHAPv2 / PEAP) unless the request says otherwise
     * @param cryptRounds    SHA-512 crypt rounds: higher = harder to crack, but FreeRADIUS pays it per PAP auth
     * @param allowCleartext allow Cleartext-Password rows via the raw radcheck API (legacy migrations only)
     */
    public record Radius(@DefaultValue("SSHA2_512") PasswordScheme defaultScheme,
                         @DefaultValue("false") boolean ntHashByDefault,
                         @DefaultValue("5000") int cryptRounds,
                         @DefaultValue("false") boolean allowCleartext) {
    }

    /**
     * Created once at startup when the admin_user table is empty.
     *
     * @param bootstrapUsername initial admin username
     * @param bootstrapPassword initial admin password (BCrypt-hashed before storage); empty = skip
     */
    public record Admin(@DefaultValue("admin") String bootstrapUsername, String bootstrapPassword) {
    }
}
