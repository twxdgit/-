package com.travelpath.controller;

import com.travelpath.model.UserFavorite;
import com.travelpath.model.User;
import com.travelpath.model.Attraction;
import com.travelpath.service.UserFavoriteService;
import com.travelpath.repository.UserRepository;
import com.travelpath.repository.AttractionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/favorites")
public class FavoriteController {

    private static final Logger logger = LoggerFactory.getLogger(FavoriteController.class);

    @Autowired
    private UserFavoriteService favoriteService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AttractionRepository attractionRepository;

    /**
     * 获取当前登录用户
     */
    private Optional<User> getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        logger.debug("当前认证信息: {}", authentication);

        if (authentication == null) {
            logger.warn("认证对象为null");
            return Optional.empty();
        }

        if (!authentication.isAuthenticated()) {
            logger.warn("用户未认证");
            return Optional.empty();
        }

        try {
            if (!(authentication.getPrincipal() instanceof UserDetails)) {
                logger.warn("Principal不是UserDetails类型: {}", authentication.getPrincipal().getClass().getName());
                return Optional.empty();
            }

            UserDetails userDetails = (UserDetails) authentication.getPrincipal();
            logger.debug("用户详情: {}", userDetails.getUsername());

            Optional<User> user = userRepository.findByEmail(userDetails.getUsername());
            if (user.isEmpty()) {
                logger.warn("通过邮箱{}未找到用户", userDetails.getUsername());
            } else {
                logger.debug("已找到用户: {}", user.get().getUsername());
            }

            return user;
        } catch (Exception e) {
            logger.error("获取当前用户时出错", e);
            return Optional.empty();
        }
    }

    /**
     * 添加收藏
     */
    @PostMapping("/add")
    public ResponseEntity<?> addFavorite(@RequestBody Map<String, Object> request) {
        try {
            Optional<User> userOpt = getCurrentUser();
            if (userOpt.isEmpty()) {
                return ResponseEntity.status(401).body(Map.of(
                        "success", false,
                        "message", "用户未登录"));
            }

            Long attractionId = Long.valueOf(request.get("attractionId").toString());
            Map<String, Object> result = favoriteService.addFavorite(userOpt.get().getId(), attractionId);

            return ResponseEntity.ok(result);

        } catch (Exception e) {
            logger.error("添加收藏失败", e);
            return ResponseEntity.status(500).body(Map.of(
                    "success", false,
                    "message", "添加收藏失败: " + e.getMessage()));
        }
    }

    /**
     * 取消收藏
     */
    @DeleteMapping("/remove")
    public ResponseEntity<?> removeFavorite(@RequestBody Map<String, Object> request) {
        try {
            Optional<User> userOpt = getCurrentUser();
            if (userOpt.isEmpty()) {
                return ResponseEntity.status(401).body(Map.of(
                        "success", false,
                        "message", "用户未登录"));
            }

            Long attractionId = Long.valueOf(request.get("attractionId").toString());
            Map<String, Object> result = favoriteService.removeFavorite(userOpt.get().getId(), attractionId);

            return ResponseEntity.ok(result);

        } catch (Exception e) {
            logger.error("取消收藏失败", e);
            return ResponseEntity.status(500).body(Map.of(
                    "success", false,
                    "message", "取消收藏失败: " + e.getMessage()));
        }
    }

    /**
     * 切换收藏状态
     */
    @PostMapping("/toggle")
    public ResponseEntity<?> toggleFavorite(@RequestBody Map<String, Object> request) {
        try {
            logger.info("收到切换收藏请求: {}", request);

            Optional<User> userOpt = getCurrentUser();
            if (userOpt.isEmpty()) {
                logger.warn("用户未登录，无法切换收藏状态");
                return ResponseEntity.status(401).body(Map.of(
                        "success", false,
                        "message", "用户未登录"));
            }

            if (request.get("attractionId") == null) {
                logger.warn("请求中缺少attractionId参数");
                return ResponseEntity.badRequest().body(Map.of(
                        "success", false,
                        "message", "请求参数缺少attractionId"));
            }

            logger.info("用户 ID: {}, 景点 ID: {}", userOpt.get().getId(), request.get("attractionId"));

            Long attractionId;
            try {
                attractionId = Long.valueOf(request.get("attractionId").toString());
            } catch (NumberFormatException e) {
                logger.warn("attractionId转换为Long类型失败: {}", request.get("attractionId"));
                return ResponseEntity.badRequest().body(Map.of(
                        "success", false,
                        "message", "景点ID格式不正确"));
            }

            Map<String, Object> result = favoriteService.toggleFavorite(userOpt.get().getId(), attractionId);
            logger.info("切换收藏结果: {}", result);

            // 添加当前收藏状态信息
            boolean isFavorited = favoriteService.isFavorited(userOpt.get().getId(), attractionId);
            result.put("isFavorited", isFavorited);
            logger.info("当前收藏状态: {}", isFavorited);

            return ResponseEntity.ok(result);

        } catch (Exception e) {
            logger.error("切换收藏状态失败", e);
            return ResponseEntity.status(500).body(Map.of(
                    "success", false,
                    "message", "操作失败: " + e.getMessage()));
        }
    }

    /**
     * 检查是否已收藏
     */
    @GetMapping("/check/{attractionId}")
    public ResponseEntity<?> checkFavorite(@PathVariable Long attractionId) {
        try {
            Optional<User> userOpt = getCurrentUser();
            if (userOpt.isEmpty()) {
                return ResponseEntity.status(401).body(Map.of(
                        "success", false,
                        "message", "用户未登录"));
            }

            boolean isFavorited = favoriteService.isFavorited(userOpt.get().getId(), attractionId);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "isFavorited", isFavorited));

        } catch (Exception e) {
            logger.error("检查收藏状态失败", e);
            return ResponseEntity.status(500).body(Map.of(
                    "success", false,
                    "message", "检查失败: " + e.getMessage()));
        }
    }

    /**
     * 获取用户收藏列表
     */
    @GetMapping("/list")
    public ResponseEntity<?> getUserFavorites() {
        try {
            Optional<User> userOpt = getCurrentUser();
            if (userOpt.isEmpty()) {
                return ResponseEntity.status(401).body(Map.of(
                        "success", false,
                        "message", "用户未登录"));
            }

            List<UserFavorite> favorites = favoriteService.getUserFavorites(userOpt.get().getId());

            // 构建返回数据，包含景点详细信息
            List<Map<String, Object>> favoriteList = favorites.stream().map(favorite -> {
                Map<String, Object> item = new HashMap<>();
                item.put("id", favorite.getId());
                item.put("attractionId", favorite.getAttraction().getId());
                item.put("attractionName", favorite.getAttraction().getName());
                item.put("attractionImageUrl", favorite.getAttraction().getImageUrl());
                item.put("attractionPopularity", favorite.getAttraction().getPopularity());
                item.put("createdAt", favorite.getCreatedAt());
                return item;
            }).collect(Collectors.toList());

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "favorites", favoriteList,
                    "total", favoriteList.size()));

        } catch (Exception e) {
            logger.error("获取收藏列表失败", e);
            return ResponseEntity.status(500).body(Map.of(
                    "success", false,
                    "message", "获取收藏列表失败: " + e.getMessage()));
        }
    }

    /**
     * 获取用户收藏的景点ID列表
     */
    @GetMapping("/ids")
    public ResponseEntity<?> getUserFavoriteIds() {
        try {
            Optional<User> userOpt = getCurrentUser();
            if (userOpt.isEmpty()) {
                return ResponseEntity.status(401).body(Map.of(
                        "success", false,
                        "message", "用户未登录"));
            }

            List<Long> favoriteIds = favoriteService.getUserFavoriteAttractionIds(userOpt.get().getId());

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "favoriteIds", favoriteIds));

        } catch (Exception e) {
            logger.error("获取收藏ID列表失败", e);
            return ResponseEntity.status(500).body(Map.of(
                    "success", false,
                    "message", "获取失败: " + e.getMessage()));
        }
    }

    /**
     * 获取景点收藏统计
     */
    @GetMapping("/count/{attractionId}")
    public ResponseEntity<?> getAttractionFavoriteCount(@PathVariable Long attractionId) {
        try {
            long count = favoriteService.getAttractionFavoriteCount(attractionId);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "count", count));

        } catch (Exception e) {
            logger.error("获取景点收藏统计失败", e);
            return ResponseEntity.status(500).body(Map.of(
                    "success", false,
                    "message", "获取统计失败: " + e.getMessage()));
        }
    }
}