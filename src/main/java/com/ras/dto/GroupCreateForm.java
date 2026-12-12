package com.ras.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * A FreeRADIUS group only exists through its rows, so creating one means
 * writing its first check or reply attribute.
 */
public class GroupCreateForm {

    @NotBlank
    @Pattern(regexp = ValidationPatterns.GROUPNAME, message = "letters, digits and . _ + : - only (max 64)")
    private String groupname;

    /** {@code reply} (radgroupreply) or {@code check} (radgroupcheck). */
    @Pattern(regexp = "^(check|reply)$")
    private String target = "reply";

    @NotBlank
    @Pattern(regexp = ValidationPatterns.ATTRIBUTE, message = "not a valid attribute name")
    private String attribute;

    @NotBlank
    @Pattern(regexp = ValidationPatterns.OPERATOR, message = "not a valid RADIUS operator")
    private String op = "=";

    @Size(max = 253)
    private String value;

    public GroupAttributeRequest toRequest() {
        return new GroupAttributeRequest(groupname, attribute, op, value);
    }

    public String getGroupname() { return groupname; }
    public void setGroupname(String groupname) { this.groupname = groupname; }
    public String getTarget() { return target; }
    public void setTarget(String target) { this.target = target; }
    public String getAttribute() { return attribute; }
    public void setAttribute(String attribute) { this.attribute = attribute; }
    public String getOp() { return op; }
    public void setOp(String op) { this.op = op; }
    public String getValue() { return value; }
    public void setValue(String value) { this.value = value; }
}
