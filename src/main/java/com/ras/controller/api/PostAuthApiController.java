package com.ras.controller.api;

import com.ras.dto.PageResponse;
import com.ras.dto.PostAuthFilter;
import com.ras.dto.RadPostAuthResponse;
import com.ras.service.PostAuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/v1/radpostauth")
@Tag(name = "radpostauth", description = "Authentication results log (read-only, written by FreeRADIUS)")
public class PostAuthApiController {

    private final PostAuthService service;

    public PostAuthApiController(PostAuthService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Search post-auth records", description = "reply = Access-Accept | Access-Reject")
    public PageResponse<RadPostAuthResponse> list(
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String reply,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @PageableDefault(size = 50, sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        return PageResponse.of(service.search(new PostAuthFilter(username, reply, from, to), pageable));
    }
}
