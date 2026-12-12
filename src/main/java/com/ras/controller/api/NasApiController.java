package com.ras.controller.api;

import com.ras.dto.NasRequest;
import com.ras.dto.NasResponse;
import com.ras.dto.PageResponse;
import com.ras.service.NasService;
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

import java.util.Map;

@RestController
@RequestMapping("/api/v1/nas")
@Tag(name = "NAS clients", description = "RADIUS clients in the nas table (loaded by FreeRADIUS with read_clients = yes)")
public class NasApiController {

    private final NasService service;

    public NasApiController(NasService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List / search NAS clients", description = "q matches nasname, shortname or description")
    public PageResponse<NasResponse> list(@RequestParam(required = false) String q,
                                          @PageableDefault(size = 20, sort = "nasname", direction = Sort.Direction.ASC) Pageable pageable) {
        return PageResponse.of(service.search(q, pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a NAS client (secret omitted)")
    public NasResponse get(@PathVariable Integer id) {
        return service.get(id);
    }

    @GetMapping("/{id}/secret")
    @Operation(summary = "Reveal the shared secret (ADMIN only, audited in the log)")
    public Map<String, String> secret(@PathVariable Integer id) {
        return Map.of("secret", service.revealSecret(id));
    }

    @PostMapping
    @Operation(summary = "Create a NAS client", description = "FreeRADIUS must be restarted to load new clients")
    public ResponseEntity<NasResponse> create(@Valid @RequestBody NasRequest request) {
        NasResponse created = service.create(request);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri()).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a NAS client", description = "Omit secret to keep the current one")
    public NasResponse update(@PathVariable Integer id, @Valid @RequestBody NasRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a NAS client")
    public void delete(@PathVariable Integer id) {
        service.delete(id);
    }
}
