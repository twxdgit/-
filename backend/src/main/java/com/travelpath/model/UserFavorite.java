package com.travelpath.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "user_favorites", uniqueConstraints = { @UniqueConstraint(columnNames = { "user_id", "attraction_id" }) })
public class UserFavorite {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "attraction_id", nullable = false)
    private Attraction attraction;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    // 默认构造函数
    public UserFavorite() {
        this.createdAt = LocalDateTime.now();
    }

    // 构造函数
    public UserFavorite(User user, Attraction attraction) {
        this.user = user;
        this.attraction = attraction;
        this.createdAt = LocalDateTime.now();
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public Attraction getAttraction() {
        return attraction;
    }

    public void setAttraction(Attraction attraction) {
        this.attraction = attraction;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public String toString() {
        return "UserFavorite{" +
                "id=" + id +
                ", userId=" + (user != null ? user.getId() : null) +
                ", attractionId=" + (attraction != null ? attraction.getId() : null) +
                ", createdAt=" + createdAt +
                '}';
    }
}