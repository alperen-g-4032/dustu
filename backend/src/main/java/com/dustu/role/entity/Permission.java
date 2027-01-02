package com.dustu.role.entity;

import com.dustu.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** Yapılabilecek bir işlem. Migration ile gelir, uygulamadan eklenmez. */
@Entity
@Table(name = "permissions")
public class Permission extends BaseEntity {

    @Column(nullable = false, updatable = false)
    private String code;

    @Column(updatable = false)
    private String description;

    protected Permission() {
    }

    public String getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }
}
