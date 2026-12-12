package com.ras.controller.api;

import com.ras.dto.PageResponse;
import com.ras.dto.UserAttributeRequest;
import com.ras.dto.UserAttributeResponse;
import com.ras.service.UserAttributeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1/radreply")
@Tag(name = "radreply", description = "User reply items (radreply), returned in Access-Accept")
public class RadReplyApiController {

    private final UserAttributeService service;

    public RadReplyApiController(UserAttributeService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List / search radreply rows by username")
    public PageResponse<UserAttributeResponse> list(@RequestParam(required = false) String username,
                                                    @PageableDefault(size = 50, sort = "id", direction = Sort.Direction.ASC) Pageable pageable) {
        return PageResponse.of(service.searchReplies(username, pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one radreply row")
    public UserAttributeResponse get(@PathVariable Long id) {
        return service.getReply(id);
    }

    @PostMapping
    @Operation(summary = "Create a radreply row")
    public ResponseEntity<UserAttributeResponse> create(@Valid @RequestBody UserAttributeRequest request) {
        UserAttributeResponse created = service.createReply(request);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri()).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Replace a radreply row")
    public UserAttributeResponse update(@PathVariable Long id, @Valid @RequestBody UserAttributeRequest request) {
        return service.updateReply(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a radreply row")
    public void delete(@PathVariable Long id) {
        service.deleteReply(id);
    }
}
