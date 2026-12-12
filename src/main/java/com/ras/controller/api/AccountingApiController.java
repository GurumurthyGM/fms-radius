package com.ras.controller.api;

import com.ras.dto.AccountingFilter;
import com.ras.dto.PageResponse;
import com.ras.dto.RadAcctResponse;
import com.ras.service.AccountingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/v1/radacct")
@Tag(name = "radacct", description = "Accounting sessions (read-only, written by FreeRADIUS)")
public class AccountingApiController {

    private final AccountingService service;

    public AccountingApiController(AccountingService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Search accounting sessions",
            description = "username is a prefix match; from/to filter acctstarttime (ISO-8601 local date-time)")
    public PageResponse<RadAcctResponse> list(
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String nasIp,
            @RequestParam(required = false) String framedIp,
            @RequestParam(required = false) Boolean online,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @PageableDefault(size = 50, sort = "radacctid", direction = Sort.Direction.DESC) Pageable pageable) {
        return PageResponse.of(service.search(new AccountingFilter(username, nasIp, framedIp, online, from, to), pageable));
    }

    @GetMapping("/{id}")
    public RadAcctResponse get(@PathVariable Long id) {
        return service.get(id);
    }
}
