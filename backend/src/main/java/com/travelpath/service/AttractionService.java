package com.travelpath.service;

import com.travelpath.model.AttractionRating;
import com.travelpath.model.Attraction;
import java.util.List;
import java.util.Map;

public interface AttractionService {
    List<Map<String, Object>> getAllAttractions();

    // 评分相关方法
    AttractionRating addRating(Long attractionId, Long userId, Integer score);

    AttractionRating updateRating(Long attractionId, Long userId, Integer score);

    void deleteRating(Long attractionId, Long userId);

    List<AttractionRating> getAttractionRatings(Long attractionId);

    Double getAttractionAverageRating(Long attractionId);

    AttractionRating getUserRating(Long attractionId, Long userId);

    // 热度相关方法
    Attraction incrementPopularity(Long attractionId);
}