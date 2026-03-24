package com.travelpath.controller;

import com.travelpath.model.AttractionRating;
import com.travelpath.model.Attraction;
import com.travelpath.model.User;
import com.travelpath.model.UserRole;
import com.travelpath.repository.AttractionRatingRepository;
import com.travelpath.repository.AttractionRepository;
import com.travelpath.repository.UserRepository;
import com.travelpath.repository.UserFavoriteRepository;
import com.travelpath.service.AttractionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final UserRepository userRepository;
    private final AttractionRatingRepository ratingRepository;
    private final AttractionRepository attractionRepository;
    private final UserFavoriteRepository userFavoriteRepository;
    private final AttractionService attractionService;
    private final PasswordEncoder passwordEncoder;

    public AdminController(UserRepository userRepository,
            AttractionRatingRepository ratingRepository,
            AttractionRepository attractionRepository,
            UserFavoriteRepository userFavoriteRepository,
            AttractionService attractionService,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.ratingRepository = ratingRepository;
        this.attractionRepository = attractionRepository;
        this.userFavoriteRepository = userFavoriteRepository;
        this.attractionService = attractionService;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping("/clear-data")
    public ResponseEntity<?> clearData() {
        try {
            ratingRepository.deleteAll();
            attractionRepository.deleteAll();
            userRepository.deleteAll();

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "数据清除成功"));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of(
                    "success", false,
                    "message", "数据清除失败: " + e.getMessage()));
        }
    }

    @PostMapping("/init-data")
    public ResponseEntity<?> initializeDemoData() {
        try {
            // 清除现有数据 (注意外键约束顺序)
            ratingRepository.deleteAll();
            // 如果存在收藏表，也需要先清除
            try {
                // 尝试清除收藏数据
                if (userFavoriteRepository != null) {
                    userFavoriteRepository.deleteAll();
                }
            } catch (Exception e) {
                // 如果收藏表不存在或清除失败，继续执行
            }
            attractionRepository.deleteAll();
            userRepository.deleteAll();

            // 定义emoji头像库（与前端保持一致）
            String[] emojiAvatars = {
                    "😀", "😁", "😂", "😃", "😄", "😅", "😆", "😇", "😈", "😉",
                    "😊", "😋", "😌", "😍", "🥰", "😘", "😗", "😙", "😚", "🥲",
                    "🤔", "🤨", "😐", "😑", "🤗", "🤩", "🥳", "😎", "🤓", "🥸"
            };

            // 创建30个模拟用户
            for (int i = 1; i <= 30; i++) {
                User user = new User();
                user.setUsername("wiki" + i);
                user.setEmail(i + "@qq.com");
                user.setPassword(passwordEncoder.encode("123456"));
                user.setRole(UserRole.USER);

                // 从emoji头像库中随机选择一个
                String selectedEmoji = emojiAvatars[(i - 1) % emojiAvatars.length];
                user.setAvatarUrl(selectedEmoji);

                userRepository.save(user);
            }

            // 获取所有用户ID
            List<User> allUsers = userRepository.findAll();

            // 为每个景点添加初始浏览量和评价
            List<Map<String, Object>> attractions = attractionService.getAllAttractions();

            // 定义热度前四的景点 (基于之前要求)
            List<String> topPopularAttractions = List.of("故宫博物院", "八达岭长城", "颐和园", "北京邮电大学");
            // 定义评分前四的景点
            List<String> topRatedAttractions = List.of("北京邮电大学", "故宫博物院", "清华大学", "北京大学");

            for (Map<String, Object> attraction : attractions) {
                Long attractionId = Long.valueOf(attraction.get("id").toString());
                String attractionName = attraction.get("name").toString();

                // 创建或获取Attraction实体
                Optional<Attraction> existingAttraction = attractionRepository.findById(attractionId);
                Attraction attractionEntity;
                if (existingAttraction.isPresent()) {
                    attractionEntity = existingAttraction.get();
                } else {
                    attractionEntity = new Attraction();
                    attractionEntity.setId(attractionId);
                    attractionEntity.setName(attractionName);
                    attractionEntity.setCategory(attraction.get("category").toString());
                    attractionEntity.setDescription(attraction.get("description").toString());
                    attractionEntity.setImageUrl(attraction.get("imageUrl").toString());
                }

                // 设置浏览量 (200-2000)
                int popularity;
                if (topPopularAttractions.contains(attractionName)) {
                    // 热度前四：1500-2000
                    popularity = (int) (Math.random() * 500) + 1500;
                } else {
                    // 其他景点：200-1000
                    popularity = (int) (Math.random() * 800) + 200;
                }
                attractionEntity.setPopularity(popularity);
                attractionRepository.save(attractionEntity);

                // 为每个景点添加评价
                int ratingCount;
                if (topRatedAttractions.contains(attractionName)) {
                    // 评分前四的景点有更多评价：15-25个
                    ratingCount = (int) (Math.random() * 10) + 15;
                } else {
                    // 其他景点：5-15个评价
                    ratingCount = (int) (Math.random() * 10) + 5;
                }

                // 随机选择用户进行评价
                List<User> shuffledUsers = new ArrayList<>(allUsers);
                Collections.shuffle(shuffledUsers);

                for (int i = 0; i < Math.min(ratingCount, allUsers.size()); i++) {
                    User user = shuffledUsers.get(i);
                    int score;

                    if ("北京邮电大学".equals(attractionName)) {
                        // 北邮固定5星
                        score = 5;
                    } else if (topRatedAttractions.contains(attractionName)) {
                        // 评分前四：4-5分
                        score = (int) (Math.random() * 2) + 4;
                    } else {
                        // 其他景点：3-5分
                        score = (int) (Math.random() * 3) + 3;
                    }

                    attractionService.addRating(attractionId, user.getId(), score);
                }
            }

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "数据初始化成功",
                    "users", allUsers.size(),
                    "attractions", attractions.size()));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(Map.of(
                    "success", false,
                    "message", "数据初始化失败: " + e.getMessage()));
        }
    }
}