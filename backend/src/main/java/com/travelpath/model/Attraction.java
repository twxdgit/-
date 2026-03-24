package com.travelpath.model;

import jakarta.persistence.*;

@Entity
@Table(name = "attractions")
public class Attraction {

    @Id
    private Long id;

    @Column(nullable = false)
    private String name;

    private String category;

    private String description;

    private String imageUrl;

    @Column(columnDefinition = "INT DEFAULT 0")
    private int popularity;

    // 无参构造函数
    public Attraction() {
    }

    // 全参数构造函数
    public Attraction(Long id, String name, String category, String description, String imageUrl, int popularity) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.description = description;
        this.imageUrl = imageUrl;
        this.popularity = popularity;
    }

    // Getter和Setter方法
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public int getPopularity() {
        return popularity;
    }

    public void setPopularity(int popularity) {
        this.popularity = popularity;
    }

    // 增加浏览量方法
    public void incrementPopularity() {
        this.popularity++;
    }
}