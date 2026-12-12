package com.ras.repository;

import com.ras.entity.RadReply;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RadReplyRepository extends JpaRepository<RadReply, Long> {

    List<RadReply> findByUsernameOrderByIdAsc(String username);

    Page<RadReply> findByUsernameContainingIgnoreCase(String username, Pageable pageable);

    @Modifying
    @Query("delete from RadReply r where r.username = :username")
    int deleteAllByUsername(@Param("username") String username);
}
