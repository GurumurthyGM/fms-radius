package com.ras.dto;

import java.io.Serializable;
import java.util.List;

/** Aggregated view of one group across radgroupcheck, radgroupreply and radusergroup. */
public record GroupResponse(String groupname, List<GroupAttributeResponse> checks,
                            List<GroupAttributeResponse> replies, List<UserGroupResponse> members)
        implements Serializable {
}
