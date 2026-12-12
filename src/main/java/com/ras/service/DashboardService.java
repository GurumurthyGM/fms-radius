package com.ras.service;

import com.ras.dto.DashboardStats;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/** Aggregates headline numbers for the dashboard. Every query is index-backed. */
@Service
@Transactional(readOnly = true)
public class DashboardService {

    private final RadiusUserService userService;
    private final GroupService groupService;
    private final NasService nasService;
    private final AccountingService accountingService;
    private final PostAuthService postAuthService;

    public DashboardService(RadiusUserService userService, GroupService groupService, NasService nasService,
                            AccountingService accountingService, PostAuthService postAuthService) {
        this.userService = userService;
        this.groupService = groupService;
        this.nasService = nasService;
        this.accountingService = accountingService;
        this.postAuthService = postAuthService;
    }

    public DashboardStats stats() {
        LocalDateTime since = LocalDateTime.now().minusHours(24);
        return new DashboardStats(
                userService.countUsers(),
                groupService.countGroups(),
                nasService.count(),
                accountingService.countOnline(),
                accountingService.onlineTrafficBytes(),
                postAuthService.countSince(PostAuthService.ACCEPT, since),
                postAuthService.countSince(PostAuthService.REJECT, since));
    }
}
