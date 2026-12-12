package com.ras.dto;

import java.util.List;

/**
 * Aggregated view of one RADIUS user across radcheck, radreply and radusergroup.
 *
 * @param passwordAttributes names of the stored password attributes (values are never returned)
 */
public record RadiusUserResponse(String username, List<String> passwordAttributes,
                                 List<UserAttributeResponse> checks, List<UserAttributeResponse> replies,
                                 List<UserGroupResponse> groups) {
}
