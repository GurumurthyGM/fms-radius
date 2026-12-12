package com.ras.controller.api;

import com.ras.dto.GroupResponse;
import com.ras.dto.PageResponse;
import com.ras.service.GroupService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/groups")
@Tag(name = "Groups", description = "Group profiles as an aggregate of radgroupcheck, radgroupreply and radusergroup")
public class GroupApiController {

    private final GroupService service;

    public GroupApiController(GroupService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List / search group names")
    public PageResponse<String> list(@RequestParam(required = false) String q,
                                     @RequestParam(defaultValue = "0") int page,
                                     @RequestParam(defaultValue = "50") int size) {
        return PageResponse.of(service.searchGroupNames(q, PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 500))));
    }

    @GetMapping("/{groupname}")
    @Operation(summary = "Get a group with its check items, reply items and members")
    public GroupResponse get(@PathVariable String groupname) {
        return service.get(groupname);
    }

    @DeleteMapping("/{groupname}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a group and all its memberships")
    public void delete(@PathVariable String groupname) {
        service.deleteGroup(groupname);
    }
}
