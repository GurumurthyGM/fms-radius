package com.ras.repository;

import com.ras.entity.RadPostAuth;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.LocalDateTime;

/** Read-only: FreeRADIUS owns all writes to radpostauth. */
public interface RadPostAuthRepository extends JpaRepository<RadPostAuth, Long>, JpaSpecificationExecutor<RadPostAuth> {

    /** Uses idx_radpostauth_authdate. */
    long countByReplyAndAuthdateAfter(String reply, LocalDateTime since);
}
