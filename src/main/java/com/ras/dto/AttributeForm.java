package com.ras.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Form-backing bean for one attribute row. The owner (username or group
 * name) comes from the URL, so it is not part of the form.
 */
public class AttributeForm {

    @NotBlank
    @Pattern(regexp = ValidationPatterns.ATTRIBUTE, message = "not a valid attribute name")
    private String attribute;

    @NotBlank
    @Pattern(regexp = ValidationPatterns.OPERATOR, message = "not a valid RADIUS operator")
    private String op = ":=";

    @Size(max = 253)
    private String value;

    public static AttributeForm of(String attribute, String op, String value) {
        AttributeForm f = new AttributeForm();
        f.attribute = attribute;
        f.op = op;
        f.value = value;
        return f;
    }

    public UserAttributeRequest toUserRequest(String username) {
        return new UserAttributeRequest(username, attribute, op, value);
    }

    public GroupAttributeRequest toGroupRequest(String groupname) {
        return new GroupAttributeRequest(groupname, attribute, op, value);
    }

    public String getAttribute() { return attribute; }
    public void setAttribute(String attribute) { this.attribute = attribute; }
    public String getOp() { return op; }
    public void setOp(String op) { this.op = op; }
    public String getValue() { return value; }
    public void setValue(String value) { this.value = value; }
}
