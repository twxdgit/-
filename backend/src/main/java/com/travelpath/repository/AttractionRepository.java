package com.travelpath.repository;

import com.travelpath.model.Attraction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AttractionRepository extends JpaRepository<Attraction, Long> {
    // 基本CRUD方法由JpaRepository提供
}