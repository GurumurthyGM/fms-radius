package com.ras.controller.api;

import com.ras.dto.PageResponse;
import com.ras.dto.UserGroupRequest;
import com.ras.dto.UserGroupResponse;
import com.ras.service.UserGroupService;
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
@RequestMapping("/api/v1/radusergroup")
@Tag(name = "radusergroup", description = "User-to-group mappings; lower priority is evaluated first")
public class UserGroupApiController {

    private final UserGroupService service;

    public UserGroupApiController(UserGroupService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List / search memberships", description = "q matches username or groupname")
    public PageResponse<UserGroupResponse> list(@RequestParam(required = false) String q,
                                                @PageableDefault(size = 50, sort = {"username", "priority"}) Pageable pageable) {
        return PageResponse.of(service.search(q, pageable));
    }

    @GetMapping("/{id}")
    public UserGroupResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @Operation(summary = "Add a user to a group")
    public ResponseEntity<UserGroupResponse> create(@Valid @RequestBody UserGroupRequest request) {
        UserGroupResponse created = service.create(request);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri()).body(created);
    }

    @PutMapping("/{id}")
    public UserGroupResponse update(@PathVariable Long id, @Valid @RequestBody UserGroupRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
