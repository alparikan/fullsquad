package com.fullsquad.repository;

import com.fullsquad.entity.Pitch;
import com.fullsquad.entity.PitchFormat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PitchRepository extends JpaRepository<Pitch, Long> {

    /** Active pitches; every filter is optional (null = no filter). */
    @Query("""
            SELECT DISTINCT p FROM Pitch p
            JOIN FETCH p.facility f
            LEFT JOIN FETCH p.features
            WHERE p.active = true
              AND (:facilityId IS NULL OR f.id = :facilityId)
              AND (:format IS NULL OR p.format = :format)
            ORDER BY p.id
            """)
    List<Pitch> search(@Param("facilityId") Long facilityId,
                       @Param("format") PitchFormat format);

    @Query("SELECT DISTINCT p FROM Pitch p JOIN FETCH p.facility LEFT JOIN FETCH p.features ORDER BY p.id")
    List<Pitch> findAllWithDetails();
}
