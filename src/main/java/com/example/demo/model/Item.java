package com.example.demo.model;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "items")
@Data
public class Item {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String description;
    private Integer price;
    private Integer stockQuantity;
    private Integer isRecommended;
    private String imageUrl;
    private boolean allergenInfoVerified;
    private Integer isActive;

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public Integer getPrice() { return price; }
    public Integer getStockQuantity() { return stockQuantity; }
    public Integer getIsRecommended() { return isRecommended; }
    public String getImageUrl() { return imageUrl; }
    public void setName(String name) { this.name = name; }
    public void setDescription(String description) { this.description = description; }
    public void setPrice(Integer price) { this.price = price; }
    public void setStockQuantity(Integer stockQuantity) { this.stockQuantity = stockQuantity; }
    public void setIsRecommended(Integer isRecommended) { this.isRecommended = isRecommended; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public Integer getIsActive() { return isActive; }
    public void setIsActive(Integer isActive) { this.isActive = isActive; }
    /** 顧客側に表示してよい商品か（is_active が 0 のときだけ非公開） */
    public boolean isPubliclyVisible() { return isActive == null || isActive != 0; }
    public boolean isAllergenInfoVerified() { return allergenInfoVerified; }
    public void setAllergenInfoVerified(boolean allergenInfoVerified) { this.allergenInfoVerified = allergenInfoVerified; }
}
