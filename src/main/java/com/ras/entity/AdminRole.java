package com.ras.entity;

/** Admin portal roles. */
public enum AdminRole {
    /** Full read/write, including NAS shared secrets and admin users. */
    ADMIN,
    /** Read-only access to the UI and GET endpoints (NOC / helpdesk). */
    VIEWER
}
