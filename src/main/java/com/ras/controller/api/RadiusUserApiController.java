package com.ras.controller.api;

import com.ras.dto.PageResponse;
import com.ras.dto.PasswordChangeRequest;
import com.ras.dto.RadiusUserCreateRequest;
import com.ras.dto.RadiusUserResponse;
import com.ras.service.RadiusUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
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

/**
 * User-level convenience API. Creating a user here writes hashed password
 * rows to radcheck ({@code := }) and group memberships in one transaction.
 */
@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "Users", description = "RADIUS users as an aggregate of radcheck, radreply and radusergroup")
public class RadiusUserApiController {

    private final RadiusUserService service;

    public RadiusUserApiController(RadiusUserService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List / search usernames", description = "Distinct usernames present in radcheck")
    public PageResponse<String> list(@RequestParam(required = false) String q,
                                     @RequestParam(defaultValue = "0") int page,
                                     @RequestParam(defaultValue = "50") int size) {
        // The query has its own ORDER BY; an unsorted PageRequest avoids conflicting sorts.
        return PageResponse.of(service.searchUsernames(q, PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 500))));
    }

    @GetMapping("/{username}")
    @Operation(summary = "Get a user with check items, reply items and groups (password values masked)")
    public RadiusUserResponse get(@PathVariable String username) {
        return service.get(username);
    }

    @PostMapping
    @Operation(summary = "Create a user with a hashed password and optional groups")
    public ResponseEntity<RadiusUserResponse> create(@Valid @RequestBody RadiusUserCreateRequest request) {
        RadiusUserResponse created = service.create(request);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{username}").buildAndExpand(created.username()).toUri()).body(created);
    }

    @PutMapping("/{username}/password")
    @Operation(summary = "Set a new password", description = "Replaces every stored password attribute of the user")
    public RadiusUserResponse changePassword(@PathVariable String username,
                                             @Valid @RequestBody PasswordChangeRequest request) {
        return service.changePassword(username, request);
    }

    @DeleteMapping("/{username}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a user from radcheck, radreply and radusergroup (accounting kept)")
    public void delete(@PathVariable String username) {
        service.delete(username);
    }
}
