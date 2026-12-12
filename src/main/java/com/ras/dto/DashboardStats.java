package com.ras.dto;

/** Headline numbers for the admin dashboard. */
public record DashboardStats(long users, long groups, long nasClients, long onlineSessions,
                             long onlineTrafficBytes, long acceptsLast24h, long rejectsLast24h) {
}
