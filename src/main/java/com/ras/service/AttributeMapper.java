package com.ras.service;

import com.ras.dto.GroupAttributeResponse;
import com.ras.dto.UserAttributeResponse;
import com.ras.entity.RadCheck;
import com.ras.entity.RadGroupCheck;
import com.ras.entity.RadGroupReply;
import com.ras.entity.RadReply;

/** Entity -> DTO mapping for attribute rows. Password values are always masked. */
final class AttributeMapper {

    private AttributeMapper() {
    }

    static UserAttributeResponse toResponse(RadCheck r) {
        return new UserAttributeResponse(r.getId(), r.getUsername(), r.getAttribute(), r.getOp().symbol(),
                RadiusAttributes.maskIfPassword(r.getAttribute(), r.getValue()));
    }

    static UserAttributeResponse toResponse(RadReply r) {
        return new UserAttributeResponse(r.getId(), r.getUsername(), r.getAttribute(), r.getOp().symbol(), r.getValue());
    }

    static GroupAttributeResponse toResponse(RadGroupCheck r) {
        return new GroupAttributeResponse(r.getId(), r.getGroupname(), r.getAttribute(), r.getOp().symbol(), r.getValue());
    }

    static GroupAttributeResponse toResponse(RadGroupReply r) {
        return new GroupAttributeResponse(r.getId(), r.getGroupname(), r.getAttribute(), r.getOp().symbol(), r.getValue());
    }
}
