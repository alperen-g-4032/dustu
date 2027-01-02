package com.dustu.product.dto;

import com.dustu.product.entity.Category;
import java.util.List;

public record CategoryResponse(
        long id, String name, String icon, Long parentId, boolean isActive, List<CategoryResponse> children) {

    /** @param children alt kategoriler, istenen sırayla */
    public static CategoryResponse from(Category category, List<Category> children) {
        return new CategoryResponse(category.getId(), category.getName(), category.getIcon(), category.getParentId(),
                category.isActive(), children.stream().map(child -> from(child, List.of())).toList());
    }
}
