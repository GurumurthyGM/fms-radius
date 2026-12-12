package com.ras.config;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;

/**
 * Enables Spring's cache abstraction. The provider is chosen in
 * application.yml ({@code spring.cache.type}):
 * <ul>
 *   <li>{@code caffeine} (default): in-process, short TTL. Each node may serve
 *       slightly stale data for up to the TTL after another node writes.</li>
 *   <li>{@code redis}: add {@code spring-boot-starter-data-redis} and set
 *       {@code spring.cache.type=redis} to share one cache (and its evictions)
 *       across every node.</li>
 * </ul>
 * Only admin-side reads are cached. FreeRADIUS queries MySQL directly and
 * is never affected by this cache.
 */
@Configuration(proxyBeanMethods = false)
@EnableCaching
public class CacheConfig {

    /** NAS client by id. */
    public static final String NAS = "nas";
    /** Group detail (check + reply + members) by group name. */
    public static final String GROUPS = "groups";
    /** Sorted list of all group names (used by dropdowns). */
    public static final String GROUP_NAMES = "groupNames";
}
