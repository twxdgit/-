package com.travelpath.service;

import com.travelpath.model.UserFavorite;
import com.travelpath.model.User;
import com.travelpath.model.Attraction;
import com.travelpath.repository.UserFavoriteRepository;
import com.travelpath.repository.UserRepository;
import com.travelpath.repository.AttractionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.HashMap;
import java.util.Map;

@Service
@Transactional
public class UserFavoriteService {

    private static final Logger logger = LoggerFactory.getLogger(UserFavoriteService.class);

    @Autowired
    private UserFavoriteRepository userFavoriteRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AttractionRepository attractionRepository;

    /**
     * 添加收藏
     */
    public Map<String, Object> addFavorite(Long userId, Long attractionId) {
        Map<String, Object> result = new HashMap<>();

        try {
            // 检查用户是否存在
            Optional<User> userOpt = userRepository.findById(userId);
            if (userOpt.isEmpty()) {
                result.put("success", false);
                result.put("message", "用户不存在");
                return result;
            }

            // 检查景点是否存在
            Optional<Attraction> attractionOpt = attractionRepository.findById(attractionId);
            if (attractionOpt.isEmpty()) {
                result.put("success", false);
                result.put("message", "景点不存在");
                return result;
            }

            // 检查是否已经收藏
            if (userFavoriteRepository.existsByUserIdAndAttractionId(userId, attractionId)) {
                result.put("success", false);
                result.put("message", "已经收藏过这个景点");
                return result;
            }

            // 创建收藏记录
            UserFavorite favorite = new UserFavorite(userOpt.get(), attractionOpt.get());
            UserFavorite savedFavorite = userFavoriteRepository.save(favorite);

            logger.info("用户 {} 收藏了景点 {}", userId, attractionId);

            result.put("success", true);
            result.put("message", "收藏成功");
            result.put("favoriteId", savedFavorite.getId());

        } catch (Exception e) {
            logger.error("添加收藏时发生错误: userId={}, attractionId={}", userId, attractionId, e);
            result.put("success", false);
            result.put("message", "收藏失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 取消收藏
     */
    public Map<String, Object> removeFavorite(Long userId, Long attractionId) {
        Map<String, Object> result = new HashMap<>();

        try {
            Optional<UserFavorite> favoriteOpt = userFavoriteRepository.findByUserIdAndAttractionId(userId,
                    attractionId);

            if (favoriteOpt.isEmpty()) {
                result.put("success", false);
                result.put("message", "未找到收藏记录");
                return result;
            }

            userFavoriteRepository.delete(favoriteOpt.get());
            logger.info("用户 {} 取消收藏景点 {}", userId, attractionId);

            result.put("success", true);
            result.put("message", "取消收藏成功");

        } catch (Exception e) {
            logger.error("取消收藏时发生错误: userId={}, attractionId={}", userId, attractionId, e);
            result.put("success", false);
            result.put("message", "取消收藏失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 切换收藏状态
     */
    public Map<String, Object> toggleFavorite(Long userId, Long attractionId) {
        boolean isFavorited = userFavoriteRepository.existsByUserIdAndAttractionId(userId, attractionId);

        if (isFavorited) {
            return removeFavorite(userId, attractionId);
        } else {
            return addFavorite(userId, attractionId);
        }
    }

    /**
     * 检查是否已收藏
     */
    public boolean isFavorited(Long userId, Long attractionId) {
        return userFavoriteRepository.existsByUserIdAndAttractionId(userId, attractionId);
    }

    /**
     * 获取用户收藏列表
     */
    public List<UserFavorite> getUserFavorites(Long userId) {
        return userFavoriteRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    /**
     * 获取用户收藏的景点ID列表
     */
    public List<Long> getUserFavoriteAttractionIds(Long userId) {
        return userFavoriteRepository.findAttractionIdsByUserId(userId);
    }

    /**
     * 获取景点收藏统计
     */
    public long getAttractionFavoriteCount(Long attractionId) {
        return userFavoriteRepository.countByAttractionId(attractionId);
    }

    /**
     * 获取用户收藏统计
     */
    public long getUserFavoriteCount(Long userId) {
        return userFavoriteRepository.countByUserId(userId);
    }
}