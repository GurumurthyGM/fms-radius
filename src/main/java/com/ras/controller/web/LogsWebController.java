package com.ras.controller.web;

import com.ras.dto.AccountingFilter;
import com.ras.dto.PostAuthFilter;
import com.ras.service.AccountingService;
import com.ras.service.PostAuthService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDateTime;

/** Read-only accounting and post-auth log views. */
@Controller
@RequestMapping("/admin")
public class LogsWebController {

    private final AccountingService accountingService;
    private final PostAuthService postAuthService;

    public LogsWebController(AccountingService accountingService, PostAuthService postAuthService) {
        this.accountingService = accountingService;
        this.postAuthService = postAuthService;
    }

    @GetMapping("/accounting")
    public String accounting(@RequestParam(required = false) String username,
                             @RequestParam(required = false) String nasIp,
                             @RequestParam(required = false) String framedIp,
                             @RequestParam(defaultValue = "false") boolean online,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
                             @RequestParam(defaultValue = "0") int page,
                             Model model) {
        AccountingFilter filter = new AccountingFilter(username, nasIp, framedIp, online, from, to);
        model.addAttribute("filter", filter);
        model.addAttribute("page", accountingService.search(filter,
                PageRequest.of(Math.max(page, 0), 50, Sort.by(Sort.Direction.DESC, "radacctid"))));
        return "accounting/list";
    }

    @GetMapping("/postauth")
    public String postAuth(@RequestParam(required = false) String username,
                           @RequestParam(required = false) String reply,
                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
                           @RequestParam(defaultValue = "0") int page,
                           Model model) {
        PostAuthFilter filter = new PostAuthFilter(username, reply, from, to);
        model.addAttribute("filter", filter);
        model.addAttribute("page", postAuthService.search(filter,
                PageRequest.of(Math.max(page, 0), 50, Sort.by(Sort.Direction.DESC, "id"))));
        return "postauth/list";
    }
}
