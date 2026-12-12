package com.ras.controller.web;

import com.ras.dto.AttributeForm;
import com.ras.dto.MembershipForm;
import com.ras.dto.PasswordForm;
import com.ras.dto.UserCreateForm;
import com.ras.dto.UserGroupRequest;
import com.ras.exception.ConflictException;
import com.ras.exception.InvalidRadiusDataException;
import com.ras.service.GroupService;
import com.ras.service.PasswordScheme;
import com.ras.service.RadiusUserService;
import com.ras.service.UserAttributeService;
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
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;

@Controller
@RequestMapping("/admin/users")
public class UserWebController {

    private final RadiusUserService userService;
    private final UserAttributeService attributeService;
    private final UserGroupService userGroupService;
    private final GroupService groupService;

    public UserWebController(RadiusUserService userService, UserAttributeService attributeService,
                             UserGroupService userGroupService, GroupService groupService) {
        this.userService = userService;
        this.attributeService = attributeService;
        this.userGroupService = userGroupService;
        this.groupService = groupService;
    }

    @ModelAttribute("schemes")
    public PasswordScheme[] schemes() {
        return PasswordScheme.values();
    }

    @GetMapping
    public String list(@RequestParam(required = false) String q, @RequestParam(defaultValue = "0") int page,
                       Model model) {
        model.addAttribute("q", q);
        model.addAttribute("page", userService.searchUsernames(q, PageRequest.of(Math.max(page, 0), 25)));
        return "users/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("form", new UserCreateForm());
        model.addAttribute("allGroups", groupService.allGroupNames());
        return "users/form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") UserCreateForm form, BindingResult binding, Model model,
                         RedirectAttributes redirect) {
        model.addAttribute("allGroups", groupService.allGroupNames());
        if (binding.hasErrors()) {
            return "users/form";
        }
        try {
            userService.create(form.toRequest());
            redirect.addFlashAttribute("success", "User " + form.getUsername() + " created.");
            return "redirect:/admin/users/" + encode(form.getUsername());
        } catch (ConflictException e) {
            binding.rejectValue("username", "duplicate", e.getMessage());
        } catch (InvalidRadiusDataException e) {
            binding.reject("invalid", e.getMessage());
        }
        return "users/form";
    }

    @GetMapping("/{username}")
    public String detail(@PathVariable String username, Model model) {
        model.addAttribute("user", userService.get(username));
        model.addAttribute("allGroups", groupService.allGroupNames());
        if (!model.containsAttribute("passwordForm")) {
            model.addAttribute("passwordForm", new PasswordForm());
        }
        model.addAttribute("checkForm", AttributeForm.of("", ":=", ""));
        model.addAttribute("replyForm", AttributeForm.of("", "=", ""));
        model.addAttribute("membershipForm", new MembershipForm());
        return "users/detail";
    }

    @PostMapping("/{username}/password")
    public String changePassword(@PathVariable String username, @Valid @ModelAttribute PasswordForm form,
                                 BindingResult binding, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            redirect.addFlashAttribute("error", FlashErrors.summarize(binding));
        } else {
            userService.changePassword(username, form.toRequest());
            redirect.addFlashAttribute("success", "Password updated for " + username + ".");
        }
        return redirectToUser(username);
    }

    @PostMapping("/{username}/delete")
    public String delete(@PathVariable String username, RedirectAttributes redirect) {
        userService.delete(username);
        redirect.addFlashAttribute("success", "User " + username + " deleted.");
        return "redirect:/admin/users";
    }

    @PostMapping("/{username}/checks")
    public String addCheck(@PathVariable String username, @Valid @ModelAttribute AttributeForm form,
                           BindingResult binding, RedirectAttributes redirect) {
        return handle(username, binding, redirect, "Check item added.",
                () -> attributeService.createCheck(form.toUserRequest(username)));
    }

    @PostMapping("/{username}/checks/{id}/delete")
    public String deleteCheck(@PathVariable String username, @PathVariable Long id, RedirectAttributes redirect) {
        attributeService.deleteCheck(id);
        redirect.addFlashAttribute("success", "Check item deleted.");
        return redirectToUser(username);
    }

    @PostMapping("/{username}/replies")
    public String addReply(@PathVariable String username, @Valid @ModelAttribute AttributeForm form,
                           BindingResult binding, RedirectAttributes redirect) {
        return handle(username, binding, redirect, "Reply item added.",
                () -> attributeService.createReply(form.toUserRequest(username)));
    }

    @PostMapping("/{username}/replies/{id}/delete")
    public String deleteReply(@PathVariable String username, @PathVariable Long id, RedirectAttributes redirect) {
        attributeService.deleteReply(id);
        redirect.addFlashAttribute("success", "Reply item deleted.");
        return redirectToUser(username);
    }

    @PostMapping("/{username}/groups")
    public String addGroup(@PathVariable String username, @Valid @ModelAttribute MembershipForm form,
                           BindingResult binding, RedirectAttributes redirect) {
        return handle(username, binding, redirect, "Added to group " + form.getName() + ".",
                () -> userGroupService.create(new UserGroupRequest(username, form.getName(), form.getPriority())));
    }

    @PostMapping("/{username}/groups/{id}/delete")
    public String removeGroup(@PathVariable String username, @PathVariable Long id, RedirectAttributes redirect) {
        userGroupService.delete(id);
        redirect.addFlashAttribute("success", "Group membership removed.");
        return redirectToUser(username);
    }

    /** Shared flow for the small inline forms: validate, call the service, flash the outcome. */
    private String handle(String username, BindingResult binding, RedirectAttributes redirect, String success,
                          Runnable action) {
        if (binding.hasErrors()) {
            redirect.addFlashAttribute("error", FlashErrors.summarize(binding));
            return redirectToUser(username);
        }
        try {
            action.run();
            redirect.addFlashAttribute("success", success);
        } catch (InvalidRadiusDataException | ConflictException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return redirectToUser(username);
    }

    private static String redirectToUser(String username) {
        return "redirect:/admin/users/" + encode(username);
    }

    static String encode(String segment) {
        return UriUtils.encodePathSegment(segment, StandardCharsets.UTF_8);
    }
}
