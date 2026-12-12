package com.ras.service;

import com.ras.dto.PostAuthFilter;
import com.ras.dto.RadPostAuthResponse;
import com.ras.entity.RadPostAuth;
import com.ras.repository.RadPostAuthRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Read-only access to radpostauth (authentication outcome log). */
@Service
@Transactional(readOnly = true)
public class PostAuthService {

    public static final String ACCEPT = "Access-Accept";
    public static final String REJECT = "Access-Reject";

    private final RadPostAuthRepository repository;

    public PostAuthService(RadPostAuthRepository repository) {
        this.repository = repository;
    }

    public Page<RadPostAuthResponse> search(PostAuthFilter filter, Pageable pageable) {
        return repository.findAll(toSpecification(filter), pageable).map(RadPostAuthResponse::from);
    }

    public long countSince(String reply, LocalDateTime since) {
        return repository.countByReplyAndAuthdateAfter(reply, since);
    }

    private static Specification<RadPostAuth> toSpecification(PostAuthFilter f) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (f.username() != null && !f.username().isBlank()) {
                predicates.add(cb.like(root.get("username"), f.username().trim() + "%"));
            }
            if (ACCEPT.equals(f.reply()) || REJECT.equals(f.reply())) {
                predicates.add(cb.equal(root.get("reply"), f.reply()));
            }
            if (f.from() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("authdate"), f.from()));
            }
            if (f.to() != null) {
                predicates.add(cb.lessThan(root.get("authdate"), f.to()));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
