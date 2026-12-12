package com.ras.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * Adds a membership from either side: on a user page {@code name} is the
 * group, on a group page it is the username.
 */
public class MembershipForm {

    @NotBlank
    @Pattern(regexp = ValidationPatterns.USERNAME, message = "invalid name")
    private String name;

    @NotNull
    @Min(0)
    @Max(1000)
    private Integer priority = 1;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Integer getPriority() { return priority; }
    public void setPriority(Integer priority) { this.priority = priority; }
}
