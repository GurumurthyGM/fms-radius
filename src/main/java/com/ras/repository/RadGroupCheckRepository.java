package com.ras.repository;

import com.ras.entity.RadGroupCheck;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RadGroupCheckRepository extends JpaRepository<RadGroupCheck, Long> {

    List<RadGroupCheck> findByGroupnameOrderByIdAsc(String groupname);

    Page<RadGroupCheck> findByGroupnameContainingIgnoreCase(String groupname, Pageable pageable);

    @Modifying
    @Query("delete from RadGroupCheck r where r.groupname = :groupname")
    int deleteAllByGroupname(@Param("groupname") String groupname);
}
