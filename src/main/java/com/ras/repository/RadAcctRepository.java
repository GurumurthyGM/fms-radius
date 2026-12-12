package com.ras.repository;

import com.ras.entity.RadAcct;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

/** Read-only: FreeRADIUS owns all writes to radacct. */
public interface RadAcctRepository extends JpaRepository<RadAcct, Long>, JpaSpecificationExecutor<RadAcct> {

    /** Uses idx_radacct_open_sessions (acctstoptime, nasipaddress). */
    long countByAcctstoptimeIsNull();

    @Query("select coalesce(sum(a.acctinputoctets), 0) + coalesce(sum(a.acctoutputoctets), 0) "
            + "from RadAcct a where a.acctstoptime is null")
    long sumOpenSessionOctets();
}
