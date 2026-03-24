package com.travelpath.repository;

import com.travelpath.model.UserFavorite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserFavoriteRepository extends JpaRepository<UserFavorite, Long> {

    /**
     * 查找用户的所有收藏
     */
    @Query("SELECT uf FROM UserFavorite uf WHERE uf.user.id = :userId ORDER BY uf.createdAt DESC")
    List<UserFavorite> findByUserIdOrderByCreatedAtDesc(@Param("userId") Long userId);

    /**
     * 查找特定用户对特定景点的收藏记录
     */
    @Query("SELECT uf FROM UserFavorite uf WHERE uf.user.id = :userId AND uf.attraction.id = :attractionId")
    Optional<UserFavorite> findByUserIdAndAttractionId(@Param("userId") Long userId,
            @Param("attractionId") Long attractionId);

    /**
     * 检查用户是否已收藏某个景点
     */
    @Query("SELECT CASE WHEN COUNT(uf) > 0 THEN true ELSE false END FROM UserFavorite uf WHERE uf.user.id = :userId AND uf.attraction.id = :attractionId")
    boolean existsByUserIdAndAttractionId(@Param("userId") Long userId, @Param("attractionId") Long attractionId);

    /**
     * 统计某个景点的收藏数量
     */
    @Query("SELECT COUNT(uf) FROM UserFavorite uf WHERE uf.attraction.id = :attractionId")
    long countByAttractionId(@Param("attractionId") Long attractionId);

    /**
     * 删除用户对特定景点的收藏
     */
    @Modifying
    @Query("DELETE FROM UserFavorite uf WHERE uf.user.id = :userId AND uf.attraction.id = :attractionId")
    void deleteByUserIdAndAttractionId(@Param("userId") Long userId, @Param("attractionId") Long attractionId);

    /**
     * 获取用户收藏的景点ID列表
     */
    @Query("SELECT uf.attraction.id FROM UserFavorite uf WHERE uf.user.id = :userId ORDER BY uf.createdAt DESC")
    List<Long> findAttractionIdsByUserId(@Param("userId") Long userId);

    /**
     * 统计用户收藏总数
     */
    @Query("SELECT COUNT(uf) FROM UserFavorite uf WHERE uf.user.id = :userId")
    long countByUserId(@Param("userId") Long userId);
}