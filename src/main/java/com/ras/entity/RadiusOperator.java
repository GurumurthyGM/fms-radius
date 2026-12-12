package com.ras.entity;

import java.util.Arrays;

/**
 * The operators FreeRADIUS accepts in the {@code op} column of the
 * radcheck / radreply / radgroupcheck / radgroupreply tables.
 *
 * <p>The meaning depends on which list the row lands in:</p>
 * <ul>
 *   <li><b>check tables</b> (radcheck, radgroupcheck): rows with {@code :=},
 *       {@code =} or {@code +=} are copied into the <em>control</em> list
 *       (configuration for this request, e.g. the "known good" password).
 *       Every other operator is a <em>comparison</em> against the incoming
 *       request: the user/group matches only if the comparison is true.</li>
 *   <li><b>reply tables</b> (radreply, radgroupreply): rows are merged into
 *       the Access-Accept reply.</li>
 * </ul>
 */
public enum RadiusOperator {

    /** Set: always replace any existing value. The right choice for passwords in radcheck. */
    SET(":="),
    /** Add only if the attribute is not already present (a group cannot override a user value). */
    EQUALS("="),
    /** Append another instance even if one exists (e.g. multiple Cisco-AVPair). */
    ADD("+="),
    /** Check item: the request attribute must equal the value. */
    COMPARE_EQUAL("=="),
    /** Check item: the request attribute must not equal the value. */
    NOT_EQUAL("!="),
    GREATER(">"),
    GREATER_EQUAL(">="),
    LESS("<"),
    LESS_EQUAL("<="),
    /** Check item: the request attribute must match the regular expression. */
    REGEX_MATCH("=~"),
    REGEX_NOT_MATCH("!~"),
    /** Check item: the attribute must be present (value ignored). */
    PRESENT("=*"),
    /** Check item: the attribute must be absent (value ignored). */
    NOT_PRESENT("!*"),
    /** Remove matching instances of the attribute. */
    REMOVE("-=");

    private final String symbol;

    RadiusOperator(String symbol) {
        this.symbol = symbol;
    }

    /** The literal stored in MySQL and understood by FreeRADIUS. */
    public String symbol() {
        return symbol;
    }

    /** True if, in a check table, this operator adds to the control list rather than comparing. */
    public boolean isAssignment() {
        return this == SET || this == EQUALS || this == ADD;
    }

    public static RadiusOperator fromSymbol(String symbol) {
        String trimmed = symbol == null ? "" : symbol.trim();
        return Arrays.stream(values())
                .filter(op -> op.symbol.equals(trimmed))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unsupported RADIUS operator: '" + symbol + "'"));
    }

    @Override
    public String toString() {
        return symbol;
    }
}
