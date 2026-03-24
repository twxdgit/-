package com.travelpath.controller;

import com.travelpath.dto.RatingRequest;
import com.travelpath.model.AttractionRating;
import com.travelpath.model.User;
import com.travelpath.model.Attraction;
import com.travelpath.service.AttractionService;
import com.travelpath.repository.AttractionRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import com.travelpath.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

@RestController
@RequestMapping("/api/attractions")
public class AttractionController {

    private static final Logger logger = LoggerFactory.getLogger(AttractionController.class);

    @Autowired
    private AttractionService attractionService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AttractionRepository attractionRepository;

    @GetMapping
    public ResponseEntity<?> getAllAttractions() {
        logger.info("获取所有景点列表");
        List<Map<String, Object>> attractions = attractionService.getAllAttractions();
        if (attractions == null || attractions.isEmpty()) {
            logger.error("景点数据加载失败或数据为空");
            return ResponseEntity.status(500).body(Map.of("success", false, "message", "景点数据加载失败或数据为空"));
        }

        Map<String, Object> response = Map.of(
                "success", true,
                "message", "获取景点列表成功",
                "data", Map.of("attractions", attractions));
        logger.info("成功获取 {} 个景点", attractions.size());
        return ResponseEntity.ok(response);
    }

    // 提交或更新评分
    @PostMapping("/{attractionId}/rating")
    public ResponseEntity<?> rateAttraction(@PathVariable Long attractionId,
            @Valid @RequestBody RatingRequest ratingRequest) {
        try {
            logger.info("收到景点评分请求 - 景点ID: {}, 评分: {}", attractionId, ratingRequest.getScore());

            // 获取当前登录用户
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication == null || !authentication.isAuthenticated()) {
                logger.warn("评分失败 - 用户未登录");
                return ResponseEntity.status(401).body(Map.of("success", false, "message", "请先登录"));
            }

            UserDetails userDetails = (UserDetails) authentication.getPrincipal();
            logger.info("当前用户: {}", userDetails.getUsername());

            // userDetails.getUsername()实际包含的是邮箱，因为JWT存储的是email
            User user = userRepository.findByEmail(userDetails.getUsername()).orElse(null);
            if (user == null) {
                logger.error("评分失败 - 找不到用户: {}", userDetails.getUsername());
                return ResponseEntity.status(401).body(Map.of("success", false, "message", "用户不存在"));
            }

            // 使用路径变量中的attractionId，忽略请求体中可能存在的attractionId
            logger.info("提交评分 - 用户ID: {}, 景点ID: {}, 评分: {}", user.getId(), attractionId, ratingRequest.getScore());
            AttractionRating rating = attractionService.addRating(attractionId, user.getId(), ratingRequest.getScore());

            // 获取更新后的平均评分
            Double averageRating = attractionService.getAttractionAverageRating(attractionId);
            logger.info("景点 {} 的新平均评分: {}", attractionId, averageRating);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "评分提交成功");
            response.put("data", Map.of(
                    "rating", rating,
                    "averageRating", averageRating));

            logger.info("评分提交成功 - 用户ID: {}, 景点ID: {}", user.getId(), attractionId);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("评分提交异常 - 景点ID: {}, 错误: {}", attractionId, e.getMessage(), e);
            return ResponseEntity.status(500).body(Map.of("success", false, "message", "评分提交失败：" + e.getMessage()));
        }
    }

    // 获取景点评分详情
    @GetMapping("/{attractionId}/rating")
    public ResponseEntity<?> getAttractionRating(@PathVariable Long attractionId) {
        try {
            logger.info("获取景点评分详情 - 景点ID: {}", attractionId);
            Double averageRating = attractionService.getAttractionAverageRating(attractionId);
            List<AttractionRating> ratings = attractionService.getAttractionRatings(attractionId);

            Map<String, Object> response = Map.of(
                    "success", true,
                    "message", "获取评分成功",
                    "data", Map.of(
                            "averageRating", averageRating,
                            "totalRatings", ratings.size(),
                            "ratings", ratings));

            logger.info("成功获取景点评分 - 景点ID: {}, 评分数量: {}, 平均分: {}",
                    attractionId, ratings.size(), averageRating);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("获取景点评分失败 - 景点ID: {}, 错误: {}", attractionId, e.getMessage(), e);
            return ResponseEntity.status(500).body(Map.of("success", false, "message", "获取评分失败：" + e.getMessage()));
        }
    }

    // 获取用户对景点的评分
    @GetMapping("/{attractionId}/user-rating")
    public ResponseEntity<?> getUserRating(@PathVariable Long attractionId) {
        try {
            logger.info("获取用户对景点的评分 - 景点ID: {}", attractionId);

            // 获取当前登录用户
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication == null || !authentication.isAuthenticated()) {
                logger.info("用户未登录，返回空评分");
                return ResponseEntity.ok(Map.of("success", true, "data", Map.of("userRating", null)));
            }

            UserDetails userDetails = (UserDetails) authentication.getPrincipal();
            // userDetails.getUsername()实际包含的是邮箱，因为JWT存储的是email
            User user = userRepository.findByEmail(userDetails.getUsername()).orElse(null);
            if (user == null) {
                logger.warn("找不到用户: {}", userDetails.getUsername());
                return ResponseEntity.ok(Map.of("success", true, "data", Map.of("userRating", null)));
            }

            logger.info("查询用户评分 - 用户ID: {}, 景点ID: {}", user.getId(), attractionId);
            AttractionRating userRating = attractionService.getUserRating(attractionId, user.getId());

            Map<String, Object> response = Map.of(
                    "success", true,
                    "message", "获取用户评分成功",
                    "data", Map.of("userRating", userRating));

            logger.info("成功获取用户评分 - 用户ID: {}, 景点ID: {}, 评分: {}",
                    user.getId(), attractionId, userRating != null ? userRating.getScore() : "无评分");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("获取用户评分失败 - 景点ID: {}, 错误: {}", attractionId, e.getMessage(), e);
            return ResponseEntity.status(500).body(Map.of("success", false, "message", "获取用户评分失败：" + e.getMessage()));
        }
    }

    // 删除用户评分
    @DeleteMapping("/{attractionId}/rating")
    public ResponseEntity<?> deleteRating(@PathVariable Long attractionId) {
        try {
            logger.info("删除用户评分 - 景点ID: {}", attractionId);

            // 获取当前登录用户
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication == null || !authentication.isAuthenticated()) {
                logger.warn("删除评分失败 - 用户未登录");
                return ResponseEntity.status(401).body(Map.of("success", false, "message", "请先登录"));
            }

            UserDetails userDetails = (UserDetails) authentication.getPrincipal();
            // userDetails.getUsername()实际包含的是邮箱，因为JWT存储的是email
            User user = userRepository.findByEmail(userDetails.getUsername()).orElse(null);
            if (user == null) {
                logger.error("删除评分失败 - 找不到用户: {}", userDetails.getUsername());
                return ResponseEntity.status(401).body(Map.of("success", false, "message", "用户不存在"));
            }

            logger.info("执行删除评分 - 用户ID: {}, 景点ID: {}", user.getId(), attractionId);
            attractionService.deleteRating(attractionId, user.getId());

            logger.info("评分删除成功 - 用户ID: {}, 景点ID: {}", user.getId(), attractionId);
            return ResponseEntity.ok(Map.of("success", true, "message", "评分删除成功"));
        } catch (Exception e) {
            logger.error("删除评分失败 - 景点ID: {}, 错误: {}", attractionId, e.getMessage(), e);
            return ResponseEntity.status(500).body(Map.of("success", false, "message", "删除评分失败：" + e.getMessage()));
        }
    }

    // 增加景点热度
    @PostMapping("/{attractionId}/popularity")
    public ResponseEntity<?> incrementPopularity(@PathVariable Long attractionId) {
        try {
            logger.info("增加景点热度请求 - 景点ID: {}", attractionId);

            // 通过服务层增加热度
            Attraction attraction = attractionService.incrementPopularity(attractionId);

            logger.info("景点热度增加成功 - 景点ID: {}, 新热度: {}", attractionId, attraction.getPopularity());

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "景点热度增加成功",
                    "data", Map.of("popularity", attraction.getPopularity())));
        } catch (Exception e) {
            logger.error("增加景点热度失败 - 景点ID: {}, 错误: {}", attractionId, e.getMessage(), e);
            return ResponseEntity.status(500).body(Map.of("success", false, "message", "增加景点热度失败: " + e.getMessage()));
        }
    }

    // 获取单个景点详情
    @GetMapping("/{attractionId}")
    public ResponseEntity<?> getAttractionById(@PathVariable Long attractionId) {
        try {
            logger.info("获取景点详情 - 景点ID: {}", attractionId);

            // 从所有景点中找到指定的景点
            List<Map<String, Object>> allAttractions = attractionService.getAllAttractions();
            Map<String, Object> attraction = allAttractions.stream()
                    .filter(a -> {
                        Object idObj = a.get("id");
                        if (idObj instanceof Integer) {
                            return Long.valueOf(((Integer) idObj).longValue()).equals(attractionId);
                        } else if (idObj instanceof Long) {
                            return ((Long) idObj).equals(attractionId);
                        }
                        return false;
                    })
                    .findFirst()
                    .orElse(null);

            if (attraction == null) {
                logger.warn("景点不存在 - 景点ID: {}", attractionId);
                return ResponseEntity.status(404).body(Map.of("success", false, "message", "景点不存在"));
            }

            Map<String, Object> response = Map.of(
                    "success", true,
                    "message", "获取景点详情成功",
                    "data", attraction);

            logger.info("成功获取景点详情 - 景点ID: {}, 评价人数: {}, 平均评分: {}",
                    attractionId, attraction.get("ratingCount"), attraction.get("rating"));
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("获取景点详情失败 - 景点ID: {}, 错误: {}", attractionId, e.getMessage(), e);
            return ResponseEntity.status(500).body(Map.of("success", false, "message", "获取景点详情失败：" + e.getMessage()));
        }
    }
}