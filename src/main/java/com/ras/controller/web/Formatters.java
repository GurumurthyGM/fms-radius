package com.ras.controller.web;

import org.springframework.stereotype.Component;

/** Display helpers used from templates as {@code ${@fmt.bytes(x)}}. */
@Component("fmt")
public class Formatters {

    private static final String[] UNITS = {"B", "KB", "MB", "GB", "TB", "PB"};

    /** Human-readable byte count (1024-based, as network gear reports octets). */
    public String bytes(Long value) {
        if (value == null) {
            return "-";
        }
        double v = value;
        int unit = 0;
        while (v >= 1024 && unit < UNITS.length - 1) {
            v /= 1024;
            unit++;
        }
        return unit == 0 ? value + " B" : String.format("%.1f %s", v, UNITS[unit]);
    }

    /** Session time in seconds as {@code 1d 02:03:04}. */
    public String duration(Long seconds) {
        if (seconds == null) {
            return "-";
        }
        long d = seconds / 86_400;
        long h = (seconds % 86_400) / 3600;
        long m = (seconds % 3600) / 60;
        long s = seconds % 60;
        return (d > 0 ? d + "d " : "") + String.format("%02d:%02d:%02d", h, m, s);
    }
}
