package com.ras.controller.web;

import com.ras.dto.NasForm;
import com.ras.exception.ConflictException;
import com.ras.exception.InvalidRadiusDataException;
import com.ras.service.NasService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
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
@RequestMapping("/admin/nas")
public class NasWebController {

    /** Reminder shown after every change: rlm_sql reads the nas table only at startup. */
    static final String RESTART_HINT = " Restart FreeRADIUS to apply NAS changes.";

    private final NasService service;

    public NasWebController(NasService service) {
        this.service = service;
    }

    @GetMapping
    public String list(@RequestParam(required = false) String q, @RequestParam(defaultValue = "0") int page,
                       Model model) {
        model.addAttribute("q", q);
        model.addAttribute("page", service.search(q, PageRequest.of(Math.max(page, 0), 20, Sort.by("nasname"))));
        return "nas/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("form", new NasForm());
        model.addAttribute("nasId", null);
        return "nas/form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") NasForm form, BindingResult binding, Model model,
                         RedirectAttributes redirect) {
        model.addAttribute("nasId", null);
        if (form.getSecret() == null || form.getSecret().isBlank()) {
            binding.rejectValue("secret", "required", "a shared secret is required");
        }
        if (binding.hasErrors()) {
            return "nas/form";
        }
        try {
            var created = service.create(form.toRequest());
            redirect.addFlashAttribute("success", "NAS " + created.nasname() + " created." + RESTART_HINT);
            return "redirect:/admin/nas";
        } catch (ConflictException e) {
            binding.rejectValue("nasname", "duplicate", e.getMessage());
        } catch (InvalidRadiusDataException e) {
            binding.rejectValue(e.getField(), "invalid", e.getMessage());
        }
        return "nas/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Integer id, Model model) {
        model.addAttribute("form", NasForm.from(service.getForEdit(id)));
        model.addAttribute("nasId", id);
        return "nas/form";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Integer id, @Valid @ModelAttribute("form") NasForm form, BindingResult binding,
                         Model model, RedirectAttributes redirect) {
        model.addAttribute("nasId", id);
        if (binding.hasErrors()) {
            return "nas/form";
        }
        try {
            var updated = service.update(id, form.toRequest());
            redirect.addFlashAttribute("success", "NAS " + updated.nasname() + " updated." + RESTART_HINT);
            return "redirect:/admin/nas";
        } catch (ConflictException e) {
            binding.rejectValue("nasname", "duplicate", e.getMessage());
        } catch (InvalidRadiusDataException e) {
            binding.rejectValue(e.getField(), "invalid", e.getMessage());
        }
        return "nas/form";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Integer id, RedirectAttributes redirect) {
        service.delete(id);
        redirect.addFlashAttribute("success", "NAS deleted." + RESTART_HINT);
        return "redirect:/admin/nas";
    }
}
