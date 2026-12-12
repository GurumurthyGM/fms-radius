package com.ras.service;

import com.ras.config.CacheConfig;
import com.ras.dto.NasRequest;
import com.ras.dto.NasResponse;
import com.ras.entity.Nas;
import com.ras.exception.ConflictException;
import com.ras.exception.InvalidRadiusDataException;
import com.ras.exception.ResourceNotFoundException;
import com.ras.repository.NasRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * NAS client management.
 *
 * <p>FreeRADIUS loads the nas table only at startup ({@code read_clients}),
 * so changes take effect after FreeRADIUS is restarted. The shared secret is
 * stored as-is because the RADIUS protocol needs the original value; this
 * service therefore never returns it except through {@link #revealSecret}.</p>
 */
@Service
@Transactional(readOnly = true)
public class NasService {

    private static final Logger log = LoggerFactory.getLogger(NasService.class);

    private final NasRepository repository;

    public NasService(NasRepository repository) {
        this.repository = repository;
    }

    public Page<NasResponse> search(String query, Pageable pageable) {
        String q = query == null ? "" : query.trim();
        Page<Nas> page = q.isEmpty()
                ? repository.findAll(pageable)
                : repository.findByNasnameContainingIgnoreCaseOrShortnameContainingIgnoreCaseOrDescriptionContainingIgnoreCase(
                q, q, q, pageable);
        return page.map(NasResponse::from);
    }

    @Cacheable(cacheNames = CacheConfig.NAS, key = "#id")
    public NasResponse get(Integer id) {
        return NasResponse.from(find(id));
    }

    /** The editable fields of a NAS for the edit form, with the secret left blank. */
    public NasRequest getForEdit(Integer id) {
        Nas n = find(id);
        return new NasRequest(n.getNasname(), n.getShortname(), n.getType(), n.getPorts(), null,
                n.getServer(), null, n.getDescription());
    }

    /** Privileged: returns the cleartext shared secret (ADMIN only, enforced in SecurityConfig). */
    public String revealSecret(Integer id) {
        log.info("NAS secret revealed for nas id={}", id);
        return find(id).getSecret();
    }

    public long count() {
        return repository.count();
    }

    @Transactional
    @CacheEvict(cacheNames = CacheConfig.NAS, allEntries = true)
    public NasResponse create(NasRequest request) {
        if (request.secret() == null || request.secret().isBlank()) {
            throw new InvalidRadiusDataException("secret", "A shared secret is required for a new NAS");
        }
        if (repository.existsByNasname(request.nasname().trim())) {
            throw new ConflictException("A NAS with address " + request.nasname() + " already exists");
        }
        Nas nas = new Nas();
        apply(nas, request);
        nas.setSecret(request.secret());
        Nas saved = repository.save(nas);
        log.info("NAS created id={} nasname={}", saved.getId(), saved.getNasname());
        return NasResponse.from(saved);
    }

    @Transactional
    @CacheEvict(cacheNames = CacheConfig.NAS, allEntries = true)
    public NasResponse update(Integer id, NasRequest request) {
        Nas nas = find(id);
        if (repository.existsByNasnameAndIdNot(request.nasname().trim(), id)) {
            throw new ConflictException("A NAS with address " + request.nasname() + " already exists");
        }
        apply(nas, request);
        // Blank secret on update means "keep the current one": the UI and API never echo it back.
        if (request.secret() != null && !request.secret().isBlank()) {
            nas.setSecret(request.secret());
        }
        log.info("NAS updated id={} nasname={}", id, nas.getNasname());
        return NasResponse.from(nas);
    }

    @Transactional
    @CacheEvict(cacheNames = CacheConfig.NAS, allEntries = true)
    public void delete(Integer id) {
        Nas nas = find(id);
        repository.delete(nas);
        log.info("NAS deleted id={} nasname={}", id, nas.getNasname());
    }

    private Nas find(Integer id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("NAS", id));
    }

    private static void apply(Nas nas, NasRequest r) {
        nas.setNasname(r.nasname().trim());
        nas.setShortname(blankToNull(r.shortname()));
        nas.setType(r.type() == null || r.type().isBlank() ? "other" : r.type().trim());
        nas.setPorts(r.ports());
        // NULL server = the "default" virtual server. An empty string would make
        // FreeRADIUS look for a virtual server literally named "".
        nas.setServer(blankToNull(r.server()));
        if (r.community() != null && !r.community().isBlank()) {
            nas.setCommunity(r.community());
        }
        nas.setDescription(blankToNull(r.description()));
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
