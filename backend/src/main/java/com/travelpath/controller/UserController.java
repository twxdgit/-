package com.travelpath.controller;

import com.travelpath.model.User;
import com.travelpath.model.AttractionRating;
import com.travelpath.repository.UserRepository;
import com.travelpath.repository.AttractionRatingRepository;
import com.travelpath.service.UserFavoriteService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/user")
public class UserController {

    private static final Logger logger = LoggerFactory.getLogger(UserController.class);

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AttractionRatingRepository ratingRepository;

    @Autowired
    private UserFavoriteService favoriteService;

    @GetMapping("/profile")
    public ResponseEntity<?> getUserProfile() {
        try {
            // 获取当前用户
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication == null || !authentication.isAuthenticated()) {
                logger.warn("获取用户资料失败 - 用户未登录");
                return ResponseEntity.status(401).body(Map.of(
                        "success", false,
                        "message", "未登录或认证失败"));
            }

            UserDetails userDetails = (UserDetails) authentication.getPrincipal();
            // userDetails.getUsername()实际包含的是邮箱，因为JWT存储的是email
            Optional<User> userOptional = userRepository.findByEmail(userDetails.getUsername());

            if (userOptional.isEmpty()) {
                logger.warn("获取用户资料失败 - 找不到用户: {}", userDetails.getUsername());
                return ResponseEntity.status(404).body(Map.of(
                        "success", false,
                        "message", "找不到用户信息"));
            }

            User user = userOptional.get();
            logger.info("获取用户资料: userId={}, username={}", user.getId(), user.getUsername());

            // 获取用户评分统计
            List<AttractionRating> userRatings = ratingRepository.findByUserId(user.getId());
            int ratingsCount = userRatings.size();
            logger.info("用户评分统计: userId={}, 评分次数={}", user.getId(), ratingsCount);

            // 获取用户收藏统计
            long favoritesCount = favoriteService.getUserFavoriteCount(user.getId());
            logger.info("用户收藏统计: userId={}, 收藏次数={}", user.getId(), favoritesCount);

            // 构建用户资料响应
            Map<String, Object> userProfile = new HashMap<>();
            userProfile.put("id", user.getId());
            userProfile.put("username", user.getUsername());
            userProfile.put("email", user.getEmail());
            userProfile.put("registrationDate", user.getRegistrationDate());

            // 用户统计数据
            Map<String, Object> stats = new HashMap<>();
            stats.put("ratings", ratingsCount);
            stats.put("favorites", (int) favoritesCount);
            // 注意：浏览次数暂时设为0，因为我们没有在后端实现浏览统计
            stats.put("views", 0);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "获取用户资料成功");
            response.put("data", Map.of(
                    "profile", userProfile,
                    "stats", stats));

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("获取用户资料失败", e);
            return ResponseEntity.status(500).body(Map.of(
                    "success", false,
                    "message", "获取用户资料失败: " + e.getMessage()));
        }
    }
}