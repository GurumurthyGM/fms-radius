package com.ras.service;

import com.ras.dto.AccountingFilter;
import com.ras.dto.RadAcctResponse;
import com.ras.entity.RadAcct;
import com.ras.exception.ResourceNotFoundException;
import com.ras.repository.RadAcctRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Read-only access to radacct. Filters are translated to equality / prefix
 * predicates on indexed columns (username, nasipaddress, framedipaddress,
 * acctstarttime, acctstoptime) so queries stay cheap on large tables.
 */
@Service
@Transactional(readOnly = true)
public class AccountingService {

    private final RadAcctRepository repository;

    public AccountingService(RadAcctRepository repository) {
        this.repository = repository;
    }

    public Page<RadAcctResponse> search(AccountingFilter filter, Pageable pageable) {
        return repository.findAll(toSpecification(filter), pageable).map(RadAcctResponse::from);
    }

    public RadAcctResponse get(Long id) {
        return repository.findById(id).map(RadAcctResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("radacct", id));
    }

    public long countOnline() {
        return repository.countByAcctstoptimeIsNull();
    }

    public long onlineTrafficBytes() {
        return repository.sumOpenSessionOctets();
    }

    private static Specification<RadAcct> toSpecification(AccountingFilter f) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (hasText(f.username())) {
                // Prefix match ("alice%") can use the username index; "%alice%" could not.
                predicates.add(cb.like(root.get("username"), f.username().trim() + "%"));
            }
            if (hasText(f.nasIp())) {
                predicates.add(cb.equal(root.get("nasipaddress"), f.nasIp().trim()));
            }
            if (hasText(f.framedIp())) {
                predicates.add(cb.equal(root.get("framedipaddress"), f.framedIp().trim()));
            }
            if (Boolean.TRUE.equals(f.onlineOnly())) {
                predicates.add(cb.isNull(root.get("acctstoptime")));
            }
            if (f.from() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("acctstarttime"), f.from()));
            }
            if (f.to() != null) {
                predicates.add(cb.lessThan(root.get("acctstarttime"), f.to()));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static boolean hasText(String s) {
        return s != null && !s.isBlank();
    }
}
