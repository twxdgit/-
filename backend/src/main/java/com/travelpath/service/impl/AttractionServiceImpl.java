package com.travelpath.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.travelpath.model.AttractionRating;
import com.travelpath.model.Attraction;
import com.travelpath.repository.AttractionRatingRepository;
import com.travelpath.repository.AttractionRepository;
import com.travelpath.service.AttractionService;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class AttractionServiceImpl implements AttractionService {

    private List<Map<String, Object>> attractions = Collections.emptyList();
    private static final Logger logger = LoggerFactory.getLogger(AttractionServiceImpl.class);

    private final ResourceLoader resourceLoader;
    private final AttractionRatingRepository ratingRepository;
    private final AttractionRepository attractionRepository;

    @Autowired
    public AttractionServiceImpl(ResourceLoader resourceLoader, AttractionRatingRepository ratingRepository,
            AttractionRepository attractionRepository) {
        this.resourceLoader = resourceLoader;
        this.ratingRepository = ratingRepository;
        this.attractionRepository = attractionRepository;
    }

    @PostConstruct
    public void init() {
        try {
            ObjectMapper mapper = new ObjectMapper();
            InputStream inputStream = TypeReference.class.getResourceAsStream("/data/attractions.json");
            Map<String, List<Map<String, Object>>> data = mapper.readValue(inputStream, new TypeReference<>() {
            });
            this.attractions = data.get("attractions");

            // 为前端兼容性添加imageUrl字段
            this.attractions.forEach(attraction -> {
                Object imagesObj = attraction.get("images");
                if (imagesObj instanceof List<?> imagesList && !imagesList.isEmpty()) {
                    // 如果images数组不为空，使用第一张图片作为imageUrl
                    attraction.put("imageUrl", imagesList.get(0).toString());
                } else {
                    // 如果没有图片，设置为空字符串
                    attraction.put("imageUrl", "");
                }
            });

            logger.info("成功加载 {} 个景点数据。", attractions.size());
        } catch (Exception e) {
            logger.error("加载景点数据时发生严重错误", e);
            this.attractions = Collections.emptyList();
        }
    }

    @Override
    public List<Map<String, Object>> getAllAttractions() {
        // 合并数据库中的热度数据
        List<Map<String, Object>> attractionsWithPopularity = new java.util.ArrayList<>();

        for (Map<String, Object> attraction : attractions) {
            Map<String, Object> attractionCopy = new java.util.HashMap<>(attraction);

            // 获取景点ID
            Object idObj = attraction.get("id");
            if (idObj != null) {
                Long attractionId;
                if (idObj instanceof Integer) {
                    attractionId = ((Integer) idObj).longValue();
                } else if (idObj instanceof Long) {
                    attractionId = (Long) idObj;
                } else {
                    continue; // 跳过无效的ID
                }

                // 从数据库获取实际热度
                Optional<Attraction> dbAttraction = attractionRepository.findById(attractionId);
                if (dbAttraction.isPresent()) {
                    attractionCopy.put("popularity", dbAttraction.get().getPopularity());
                    logger.debug("景点 {} 从数据库获取热度: {}", attractionId, dbAttraction.get().getPopularity());
                } else {
                    // 如果数据库中没有记录，使用默认值0
                    attractionCopy.put("popularity", 0);
                }

                // 从数据库获取实际评分数据
                Double averageRating = getAttractionAverageRating(attractionId);
                Long ratingCount = ratingRepository.countByAttractionId(attractionId);

                if (averageRating != null && averageRating > 0) {
                    attractionCopy.put("rating", averageRating);
                    logger.debug("景点 {} 从数据库获取平均评分: {}", attractionId, averageRating);
                } else {
                    attractionCopy.put("rating", 0.0);
                }

                // 添加评价人数
                attractionCopy.put("ratingCount", ratingCount);
                logger.debug("景点 {} 评价人数: {}", attractionId, ratingCount);
            }

            attractionsWithPopularity.add(attractionCopy);
        }

        logger.info("返回 {} 个景点，已合并数据库热度数据", attractionsWithPopularity.size());
        return attractionsWithPopularity;
    }

    @Override
    @Transactional
    public AttractionRating addRating(Long attractionId, Long userId, Integer score) {
        // 检查用户是否已经评分
        Optional<AttractionRating> existingRating = ratingRepository.findByAttractionIdAndUserId(attractionId, userId);
        if (existingRating.isPresent()) {
            // 如果已经评分，更新评分
            return updateRating(attractionId, userId, score);
        }

        // 创建新评分
        AttractionRating rating = new AttractionRating(attractionId, userId, score);
        return ratingRepository.save(rating);
    }

    @Override
    @Transactional
    public AttractionRating updateRating(Long attractionId, Long userId, Integer score) {
        Optional<AttractionRating> existingRating = ratingRepository.findByAttractionIdAndUserId(attractionId, userId);
        if (existingRating.isPresent()) {
            AttractionRating rating = existingRating.get();
            rating.setScore(score);
            return ratingRepository.save(rating);
        } else {
            // 如果不存在，创建新评分
            return addRating(attractionId, userId, score);
        }
    }

    @Override
    @Transactional
    public void deleteRating(Long attractionId, Long userId) {
        ratingRepository.deleteByAttractionIdAndUserId(attractionId, userId);
    }

    @Override
    public List<AttractionRating> getAttractionRatings(Long attractionId) {
        return ratingRepository.findByAttractionId(attractionId);
    }

    @Override
    public Double getAttractionAverageRating(Long attractionId) {
        return ratingRepository.getAverageRatingByAttractionId(attractionId);
    }

    @Override
    public AttractionRating getUserRating(Long attractionId, Long userId) {
        return ratingRepository.findByAttractionIdAndUserId(attractionId, userId).orElse(null);
    }

    @Override
    @Transactional
    public Attraction incrementPopularity(Long attractionId) {
        logger.info("增加景点热度 - 景点ID: {}", attractionId);

        // 查找或创建景点记录
        Optional<Attraction> attractionOpt = attractionRepository.findById(attractionId);
        Attraction attraction;

        if (attractionOpt.isPresent()) {
            attraction = attractionOpt.get();
            logger.info("找到现有景点记录 - ID: {}, 当前热度: {}", attractionId, attraction.getPopularity());
            // 增加热度
            attraction.incrementPopularity();
            attraction = attractionRepository.save(attraction);
        } else {
            // 如果数据库中没有这个景点，创建新记录
            attraction = new Attraction();
            attraction.setId(attractionId);
            attraction.setName("未知景点");
            attraction.setPopularity(1); // 直接设置为1，不需要调用increment
            logger.info("创建新景点记录 - ID: {}", attractionId);
            attraction = attractionRepository.save(attraction);
        }

        logger.info("景点热度更新成功 - ID: {}, 新热度: {}", attractionId, attraction.getPopularity());
        return attraction;
    }
}