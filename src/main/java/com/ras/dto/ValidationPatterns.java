package com.ras.dto;

/**
 * Regular expressions shared by request DTOs. They keep values that
 * FreeRADIUS would reject (or that would break xlat expansion in queries)
 * out of the database.
 */
public final class ValidationPatterns {

    /**
     * RADIUS usernames: letters, digits and the punctuation used by realms and
     * MAC-auth (user@realm, DOMAIN.user, aa-bb-cc-dd-ee-ff). No spaces, which
     * filter_username rejects anyway.
     */
    public static final String USERNAME = "^[A-Za-z0-9._@+:\\-]{1,64}$";

    /** Group names: same alphabet as usernames, without '@'. */
    public static final String GROUPNAME = "^[A-Za-z0-9._+:\\-]{1,64}$";

    /** Dictionary attribute names, including vendor attributes like Cisco-AVPair or tagged Tunnel-Type:1. */
    public static final String ATTRIBUTE = "^[A-Za-z0-9][A-Za-z0-9.:\\-]{0,63}$";

    /** Every operator FreeRADIUS accepts in the op column. */
    public static final String OPERATOR = "^(:=|=|\\+=|==|!=|>|>=|<|<=|=~|!~|=\\*|!\\*|-=)$";

    private ValidationPatterns() {
    }
}
