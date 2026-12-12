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
@RequestMapping("/api/v1/radgroupcheck")
@Tag(name = "radgroupcheck", description = "Group check items (radgroupcheck), e.g. Simultaneous-Use")
public class RadGroupCheckApiController {

    private final GroupService service;

    public RadGroupCheckApiController(GroupService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List / search radgroupcheck rows by group name")
    public PageResponse<GroupAttributeResponse> list(@RequestParam(required = false) String groupname,
                                                     @PageableDefault(size = 50, sort = "id", direction = Sort.Direction.ASC) Pageable pageable) {
        return PageResponse.of(service.searchChecks(groupname, pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one radgroupcheck row")
    public GroupAttributeResponse get(@PathVariable Long id) {
        return service.getCheck(id);
    }

    @PostMapping
    @Operation(summary = "Create a radgroupcheck row")
    public ResponseEntity<GroupAttributeResponse> create(@Valid @RequestBody GroupAttributeRequest request) {
        GroupAttributeResponse created = service.createCheck(request);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri()).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Replace a radgroupcheck row")
    public GroupAttributeResponse update(@PathVariable Long id, @Valid @RequestBody GroupAttributeRequest request) {
        return service.updateCheck(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a radgroupcheck row")
    public void delete(@PathVariable Long id) {
        service.deleteCheck(id);
    }
}
