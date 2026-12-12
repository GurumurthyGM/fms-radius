package com.ras.controller.web;

import com.ras.dto.AccountingFilter;
import com.ras.dto.PostAuthFilter;
import com.ras.service.AccountingService;
import com.ras.service.DashboardService;
import com.ras.service.PostAuthService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/admin")
public class DashboardController {

    private final DashboardService dashboardService;
    private final AccountingService accountingService;
    private final PostAuthService postAuthService;

    public DashboardController(DashboardService dashboardService, AccountingService accountingService,
                               PostAuthService postAuthService) {
        this.dashboardService = dashboardService;
        this.accountingService = accountingService;
        this.postAuthService = postAuthService;
    }

    @GetMapping
    public String dashboard(Model model) {
        model.addAttribute("stats", dashboardService.stats());
        model.addAttribute("recentAuth", postAuthService.search(new PostAuthFilter(null, null, null, null),
                PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "id"))).getContent());
        model.addAttribute("onlineSessions", accountingService.search(
                new AccountingFilter(null, null, null, true, null, null),
                PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "radacctid"))).getContent());
        return "dashboard";
    }
}
