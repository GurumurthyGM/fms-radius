package com.ras.repository;

import com.ras.entity.RadCheck;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

/**
 * radcheck access. All per-user lookups hit the {@code username(32)} index,
 * the same index FreeRADIUS's authorize_check_query uses.
 */
public interface RadCheckRepository extends JpaRepository<RadCheck, Long> {

    /** Same ordering FreeRADIUS uses ({@code ORDER BY id}). */
    List<RadCheck> findByUsernameOrderByIdAsc(String username);

    Page<RadCheck> findByUsernameContainingIgnoreCase(String username, Pageable pageable);

    boolean existsByUsername(String username);

    List<RadCheck> findByUsernameAndAttributeIn(String username, Collection<String> attributes);

    @Modifying
    @Query("delete from RadCheck r where r.username = :username and r.attribute in :attributes")
    int deleteByUsernameAndAttributeIn(@Param("username") String username,
                                       @Param("attributes") Collection<String> attributes);

    @Modifying
    @Query("delete from RadCheck r where r.username = :username")
    int deleteAllByUsername(@Param("username") String username);

    /**
     * A RADIUS "user" has no table of its own: it exists as soon as it owns at
     * least one radcheck row. This lists those distinct usernames.
     */
    @Query(value = "select distinct r.username from RadCheck r "
            + "where lower(r.username) like lower(concat('%', :q, '%')) order by r.username",
            countQuery = "select count(distinct r.username) from RadCheck r "
                    + "where lower(r.username) like lower(concat('%', :q, '%'))")
    Page<String> findDistinctUsernames(@Param("q") String query, Pageable pageable);

    @Query("select count(distinct r.username) from RadCheck r")
    long countDistinctUsernames();
}
