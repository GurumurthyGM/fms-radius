package com.ras.controller.web;

import com.ras.dto.AttributeForm;
import com.ras.dto.GroupCreateForm;
import com.ras.dto.MembershipForm;
import com.ras.dto.UserGroupRequest;
import com.ras.exception.ConflictException;
import com.ras.exception.InvalidRadiusDataException;
import com.ras.service.GroupService;
import com.ras.service.UserGroupService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/groups")
public class GroupWebController {

    private final GroupService groupService;
    private final UserGroupService userGroupService;

    public GroupWebController(GroupService groupService, UserGroupService userGroupService) {
        this.groupService = groupService;
        this.userGroupService = userGroupService;
    }

    @GetMapping
    public String list(@RequestParam(required = false) String q, @RequestParam(defaultValue = "0") int page,
                       Model model) {
        model.addAttribute("q", q);
        model.addAttribute("page", groupService.searchGroupNames(q, PageRequest.of(Math.max(page, 0), 25)));
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new GroupCreateForm());
        }
        return "groups/list";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") GroupCreateForm form, BindingResult binding,
                         RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            redirect.addFlashAttribute("error", FlashErrors.summarize(binding));
            return "redirect:/admin/groups";
        }
        try {
            if ("check".equals(form.getTarget())) {
                groupService.createCheck(form.toRequest());
            } else {
                groupService.createReply(form.toRequest());
            }
            redirect.addFlashAttribute("success", "Group " + form.getGroupname() + " saved.");
            return redirectToGroup(form.getGroupname());
        } catch (InvalidRadiusDataException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return "redirect:/admin/groups";
        }
    }

    @GetMapping("/{groupname}")
    public String detail(@PathVariable String groupname, Model model) {
        model.addAttribute("group", groupService.get(groupname));
        model.addAttribute("checkForm", AttributeForm.of("", "==", ""));
        model.addAttribute("replyForm", AttributeForm.of("", "=", ""));
        model.addAttribute("membershipForm", new MembershipForm());
        return "groups/detail";
    }

    @PostMapping("/{groupname}/delete")
    public String delete(@PathVariable String groupname, RedirectAttributes redirect) {
        groupService.deleteGroup(groupname);
        redirect.addFlashAttribute("success", "Group " + groupname + " and its memberships deleted.");
        return "redirect:/admin/groups";
    }

    @PostMapping("/{groupname}/checks")
    public String addCheck(@PathVariable String groupname, @Valid @ModelAttribute AttributeForm form,
                           BindingResult binding, RedirectAttributes redirect) {
        return handle(groupname, binding, redirect, "Check item added.",
                () -> groupService.createCheck(form.toGroupRequest(groupname)));
    }

    @PostMapping("/{groupname}/checks/{id}/delete")
    public String deleteCheck(@PathVariable String groupname, @PathVariable Long id, RedirectAttributes redirect) {
        groupService.deleteCheck(id);
        redirect.addFlashAttribute("success", "Check item deleted.");
        return afterRowDelete(groupname);
    }

    @PostMapping("/{groupname}/replies")
    public String addReply(@PathVariable String groupname, @Valid @ModelAttribute AttributeForm form,
                           BindingResult binding, RedirectAttributes redirect) {
        return handle(groupname, binding, redirect, "Reply item added.",
                () -> groupService.createReply(form.toGroupRequest(groupname)));
    }

    @PostMapping("/{groupname}/replies/{id}/delete")
    public String deleteReply(@PathVariable String groupname, @PathVariable Long id, RedirectAttributes redirect) {
        groupService.deleteReply(id);
        redirect.addFlashAttribute("success", "Reply item deleted.");
        return afterRowDelete(groupname);
    }

    @PostMapping("/{groupname}/members")
    public String addMember(@PathVariable String groupname, @Valid @ModelAttribute MembershipForm form,
                            BindingResult binding, RedirectAttributes redirect) {
        return handle(groupname, binding, redirect, form.getName() + " added to the group.",
                () -> userGroupService.create(new UserGroupRequest(form.getName(), groupname, form.getPriority())));
    }

    @PostMapping("/{groupname}/members/{id}/delete")
    public String removeMember(@PathVariable String groupname, @PathVariable Long id, RedirectAttributes redirect) {
        userGroupService.delete(id);
        redirect.addFlashAttribute("success", "Member removed.");
        return afterRowDelete(groupname);
    }

    private String handle(String groupname, BindingResult binding, RedirectAttributes redirect, String success,
                          Runnable action) {
        if (binding.hasErrors()) {
            redirect.addFlashAttribute("error", FlashErrors.summarize(binding));
            return redirectToGroup(groupname);
        }
        try {
            action.run();
            redirect.addFlashAttribute("success", success);
        } catch (InvalidRadiusDataException | ConflictException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return redirectToGroup(groupname);
    }

    /** Deleting the last row makes the group cease to exist; go back to the list in that case. */
    private String afterRowDelete(String groupname) {
        try {
            groupService.get(groupname);
            return redirectToGroup(groupname);
        } catch (com.ras.exception.ResourceNotFoundException e) {
            return "redirect:/admin/groups";
        }
    }

    private static String redirectToGroup(String groupname) {
        return "redirect:/admin/groups/" + UserWebController.encode(groupname);
    }
}
