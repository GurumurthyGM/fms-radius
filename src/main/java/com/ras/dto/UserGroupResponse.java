package com.ras.dto;

import com.ras.entity.RadUserGroup;

import java.io.Serializable;

public record UserGroupResponse(Long id, String username, String groupname, int priority) implements Serializable {

    public static UserGroupResponse from(RadUserGroup g) {
        return new UserGroupResponse(g.getId(), g.getUsername(), g.getGroupname(), g.getPriority());
    }
}
