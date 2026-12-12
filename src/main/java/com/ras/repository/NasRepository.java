package com.ras.repository;

import com.ras.entity.Nas;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NasRepository extends JpaRepository<Nas, Integer> {

    boolean existsByNasname(String nasname);

    boolean existsByNasnameAndIdNot(String nasname, Integer id);

    Page<Nas> findByNasnameContainingIgnoreCaseOrShortnameContainingIgnoreCaseOrDescriptionContainingIgnoreCase(
            String nasname, String shortname, String description, Pageable pageable);
}
