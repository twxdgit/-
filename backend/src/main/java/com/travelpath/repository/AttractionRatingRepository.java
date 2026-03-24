package com.travelpath.repository;

import com.travelpath.model.AttractionRating;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AttractionRatingRepository extends JpaRepository<AttractionRating, Long> {

    /**
     * 查找特定景点的所有评分
     */
    List<AttractionRating> findByAttractionId(Long attractionId);

    /**
     * 查找特定用户的所有评分
     */
    List<AttractionRating> findByUserId(Long userId);

    /**
     * 查找特定用户对特定景点的评分
     */
    Optional<AttractionRating> findByAttractionIdAndUserId(Long attractionId, Long userId);

    /**
     * 计算景点的平均评分
     */
    @Query("SELECT AVG(r.score) FROM AttractionRating r WHERE r.attractionId = ?1")
    Double getAverageRatingByAttractionId(Long attractionId);

    /**
     * 计算景点的评分次数
     */
    @Query("SELECT COUNT(r) FROM AttractionRating r WHERE r.attractionId = ?1")
    Long countByAttractionId(Long attractionId);

    /**
     * 删除用户对景点的评分
     */
    void deleteByAttractionIdAndUserId(Long attractionId, Long userId);
}