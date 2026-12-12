package com.ras.repository;

import com.ras.entity.RadUserGroup;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RadUserGroupRepository extends JpaRepository<RadUserGroup, Long> {

    /** Same ordering as FreeRADIUS's group_membership_query. */
    List<RadUserGroup> findByUsernameOrderByPriorityAsc(String username);

    List<RadUserGroup> findByGroupnameOrderByUsernameAsc(String groupname);

    Page<RadUserGroup> findByUsernameContainingIgnoreCaseOrGroupnameContainingIgnoreCase(
            String username, String groupname, Pageable pageable);

    boolean existsByUsernameAndGroupname(String username, String groupname);

    long countByGroupname(String groupname);

    @Modifying
    @Query("delete from RadUserGroup g where g.username = :username")
    int deleteAllByUsername(@Param("username") String username);

    @Modifying
    @Query("delete from RadUserGroup g where g.groupname = :groupname")
    int deleteAllByGroupname(@Param("groupname") String groupname);

    /**
     * FreeRADIUS has no "groups" table: a group exists if any of
     * radgroupcheck, radgroupreply or radusergroup mentions it.
     * UNION de-duplicates across the three tables.
     */
    @Query(value = "select g.groupname from ("
            + " select groupname from radgroupcheck"
            + " union select groupname from radgroupreply"
            + " union select groupname from radusergroup) g"
            + " where lower(g.groupname) like lower(concat('%', :q, '%'))"
            + " order by g.groupname",
            countQuery = "select count(*) from ("
                    + " select groupname from radgroupcheck"
                    + " union select groupname from radgroupreply"
                    + " union select groupname from radusergroup) g"
                    + " where lower(g.groupname) like lower(concat('%', :q, '%'))",
            nativeQuery = true)
    Page<String> findDistinctGroupnames(@Param("q") String query, Pageable pageable);

    @Query(value = "select g.groupname from ("
            + " select groupname from radgroupcheck"
            + " union select groupname from radgroupreply"
            + " union select groupname from radusergroup) g order by g.groupname",
            nativeQuery = true)
    List<String> findAllGroupnames();
}
