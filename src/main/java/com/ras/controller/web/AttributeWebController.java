package com.ras.controller.web;

import com.ras.dto.AttributeForm;
import com.ras.dto.GroupAttributeResponse;
import com.ras.dto.UserAttributeResponse;
import com.ras.exception.InvalidRadiusDataException;
import com.ras.exception.ResourceNotFoundException;
import com.ras.service.GroupService;
import com.ras.service.RadiusAttributes;
import com.ras.service.UserAttributeService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * One edit page for a row of any of the four attribute tables
 * ({@code radcheck}, {@code radreply}, {@code radgroupcheck}, {@code radgroupreply}).
 */
@Controller
@RequestMapping("/admin/attributes/{table}/{id}")
public class AttributeWebController {

    private final UserAttributeService userAttributes;
    private final GroupService groups;

    public AttributeWebController(UserAttributeService userAttributes, GroupService groups) {
        this.userAttributes = userAttributes;
        this.groups = groups;
    }

    /** What the template needs to know about the row being edited. */
    record RowInfo(String table, Long id, String ownerLabel, String owner, String backUrl, AttributeForm form) {
    }

    @GetMapping("/edit")
    public String edit(@PathVariable String table, @PathVariable Long id, Model model,
                       RedirectAttributes redirect) {
        RowInfo row = load(table, id);
        if ("radcheck".equals(table) && RadiusAttributes.isPasswordAttribute(row.form().getAttribute())) {
            redirect.addFlashAttribute("error", "Password rows are changed with the password form, which hashes the value.");
            return "redirect:" + row.backUrl();
        }
        model.addAttribute("row", row);
        model.addAttribute("form", row.form());
        return "attributes/edit";
    }

    @PostMapping
    public String update(@PathVariable String table, @PathVariable Long id,
                         @Valid @ModelAttribute("form") AttributeForm form, BindingResult binding,
                         Model model, RedirectAttributes redirect) {
        RowInfo row = load(table, id);
        model.addAttribute("row", row);
        if (binding.hasErrors()) {
            return "attributes/edit";
        }
        try {
            switch (table) {
                case "radcheck" -> userAttributes.updateCheck(id, form.toUserRequest(row.owner()));
                case "radreply" -> userAttributes.updateReply(id, form.toUserRequest(row.owner()));
                case "radgroupcheck" -> groups.updateCheck(id, form.toGroupRequest(row.owner()));
                case "radgroupreply" -> groups.updateReply(id, form.toGroupRequest(row.owner()));
                default -> throw new ResourceNotFoundException("Table", table);
            }
        } catch (InvalidRadiusDataException e) {
            binding.rejectValue(e.getField(), "invalid", e.getMessage());
            return "attributes/edit";
        }
        redirect.addFlashAttribute("success", form.getAttribute() + " updated.");
        return "redirect:" + row.backUrl();
    }

    private RowInfo load(String table, Long id) {
        return switch (table) {
            case "radcheck" -> user(table, id, userAttributes.getCheck(id));
            case "radreply" -> user(table, id, userAttributes.getReply(id));
            case "radgroupcheck" -> group(table, id, groups.getCheck(id));
            case "radgroupreply" -> group(table, id, groups.getReply(id));
            default -> throw new ResourceNotFoundException("Table", table);
        };
    }

    private static RowInfo user(String table, Long id, UserAttributeResponse r) {
        return new RowInfo(table, id, "User", r.username(), "/admin/users/" + UserWebController.encode(r.username()),
                AttributeForm.of(r.attribute(), r.op(), r.value()));
    }

    private static RowInfo group(String table, Long id, GroupAttributeResponse r) {
        return new RowInfo(table, id, "Group", r.groupname(), "/admin/groups/" + UserWebController.encode(r.groupname()),
                AttributeForm.of(r.attribute(), r.op(), r.value()));
    }
}
