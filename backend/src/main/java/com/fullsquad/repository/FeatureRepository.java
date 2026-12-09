package com.fullsquad.repository;

import com.fullsquad.entity.Feature;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FeatureRepository extends JpaRepository<Feature, Long> {

    boolean existsByName(String name);
}
