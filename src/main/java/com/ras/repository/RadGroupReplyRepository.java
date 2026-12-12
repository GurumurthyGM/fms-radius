package com.ras.repository;

import com.ras.entity.RadGroupReply;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RadGroupReplyRepository extends JpaRepository<RadGroupReply, Long> {

    List<RadGroupReply> findByGroupnameOrderByIdAsc(String groupname);

    Page<RadGroupReply> findByGroupnameContainingIgnoreCase(String groupname, Pageable pageable);

    @Modifying
    @Query("delete from RadGroupReply r where r.groupname = :groupname")
    int deleteAllByGroupname(@Param("groupname") String groupname);
}
