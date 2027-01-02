package com.dustu.product.entity;

import com.dustu.common.entity.UpdatableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** En fazla iki seviyelidir (K-12). Üst kategorinin {@code parentId} alanı boştur. */
@Entity
@Table(name = "categories")
public class Category extends UpdatableEntity {

    @Column(nullable = false)
    private String name;

    private String icon;

    private Long parentId;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    protected Category() {
    }

    public Category(String name, String icon, Long parentId) {
        this.name = name;
        this.icon = icon;
        this.parentId = parentId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
