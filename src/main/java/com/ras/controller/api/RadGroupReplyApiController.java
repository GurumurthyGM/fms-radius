package com.ras.controller.api;

import com.ras.dto.GroupAttributeRequest;
import com.ras.dto.GroupAttributeResponse;
import com.ras.dto.PageResponse;
import com.ras.service.GroupService;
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
@RequestMapping("/api/v1/radgroupreply")
@Tag(name = "radgroupreply", description = "Group reply items (radgroupreply), e.g. VLAN assignment")
public class RadGroupReplyApiController {

    private final GroupService service;

    public RadGroupReplyApiController(GroupService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List / search radgroupreply rows by group name")
    public PageResponse<GroupAttributeResponse> list(@RequestParam(required = false) String groupname,
                                                     @PageableDefault(size = 50, sort = "id", direction = Sort.Direction.ASC) Pageable pageable) {
        return PageResponse.of(service.searchReplies(groupname, pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one radgroupreply row")
    public GroupAttributeResponse get(@PathVariable Long id) {
        return service.getReply(id);
    }

    @PostMapping
    @Operation(summary = "Create a radgroupreply row")
    public ResponseEntity<GroupAttributeResponse> create(@Valid @RequestBody GroupAttributeRequest request) {
        GroupAttributeResponse created = service.createReply(request);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri()).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Replace a radgroupreply row")
    public GroupAttributeResponse update(@PathVariable Long id, @Valid @RequestBody GroupAttributeRequest request) {
        return service.updateReply(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a radgroupreply row")
    public void delete(@PathVariable Long id) {
        service.deleteReply(id);
    }
}
