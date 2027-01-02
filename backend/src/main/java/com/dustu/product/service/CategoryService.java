package com.dustu.product.service;

import com.dustu.common.error.ApiException;
import com.dustu.common.error.ErrorCode;
import com.dustu.common.error.FieldMessage;
import com.dustu.product.dto.CategoryPatch;
import com.dustu.product.dto.CategoryRequest;
import com.dustu.product.dto.CategoryResponse;
import com.dustu.product.entity.Category;
import com.dustu.product.repository.CategoryRepository;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** İki seviyeli kategoriler (G-24, K-12). */
@Service
public class CategoryService {

    private final CategoryRepository categories;

    CategoryService(CategoryRepository categories) {
        this.categories = categories;
    }

    /** Kapalı üst kategorinin altları da gelmez. */
    @Transactional(readOnly = true)
    public List<CategoryResponse> listActive() {
        return tree(Category::isActive);
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> listAll() {
        return tree(category -> true);
    }

    @Transactional
    public CategoryResponse create(CategoryRequest request) {
        Long parentId = request.parentId();
        if (parentId != null) {
            checkParent(lock(Set.of(parentId)).get(parentId));
        }
        checkName(parentId, request.name(), null);
        return CategoryResponse.from(
                categories.save(new Category(request.name(), request.icon(), parentId)), List.of());
    }

    @Transactional
    public CategoryResponse update(long id, CategoryPatch patch) {
        Long newParentId = patch.parentId().value();
        Set<Long> ids = new HashSet<>(Set.of(id));
        if (newParentId != null) {
            ids.add(newParentId);
        }
        Map<Long, Category> locked = lock(ids);
        Category category = found(locked.get(id));
        if (newParentId != null) {
            checkParent(locked.get(newParentId));
            if (newParentId == id || categories.existsByParentId(id)) {
                throw new ApiException(ErrorCode.CATEGORY_DEPTH_EXCEEDED);
            }
        }
        Long parentId = patch.parentId().isPresent() ? newParentId : category.getParentId();
        checkName(parentId, patch.name().isPresent() ? patch.name().value() : category.getName(), id);

        category.setParentId(parentId);
        patch.name().ifPresent(category::setName);
        patch.icon().ifPresent(category::setIcon);
        patch.isActive().ifPresent(category::setActive);
        return CategoryResponse.from(category, categories.findChildrenByName(id));
    }

    @Transactional
    public void delete(long id) {
        Category category = found(lock(Set.of(id)).get(id));
        if (categories.existsByParentId(id) || categories.hasProducts(id)) {
            throw new ApiException(ErrorCode.CATEGORY_IN_USE);
        }
        categories.delete(category);
    }

    /** Üründe seçilebilecek kategori: kendisi ve varsa üst kategorisi açık olmalı. */
    @Transactional
    public Category getUsable(long id) {
        Category category = categories.findByIdForShare(id)
                .orElseThrow(() -> ApiException.invalid(FieldMessage.CATEGORY_NOT_FOUND.on("categoryId")));
        boolean usable = category.isActive() && (category.getParentId() == null
                || categories.findById(category.getParentId()).orElseThrow().isActive());
        if (!usable) {
            throw new ApiException(ErrorCode.CATEGORY_INACTIVE);
        }
        return category;
    }

    private List<CategoryResponse> tree(Predicate<Category> filter) {
        List<Category> all = categories.findAllByName().stream().filter(filter).toList();
        Map<Long, List<Category>> children = all.stream().filter(category -> category.getParentId() != null)
                .collect(Collectors.groupingBy(Category::getParentId));
        return all.stream().filter(category -> category.getParentId() == null)
                .map(top -> CategoryResponse.from(top, children.getOrDefault(top.getId(), List.of())))
                .toList();
    }

    /** Üst kategori de kilitlenir; yoksa aynı anda o da başkasının altına taşınıp üçüncü seviye oluşabilir. */
    private Map<Long, Category> lock(Set<Long> ids) {
        return categories.findAllForUpdate(ids).stream()
                .collect(Collectors.toMap(Category::getId, Function.identity()));
    }

    private static Category found(Category category) {
        if (category == null) {
            throw new ApiException(ErrorCode.NOT_FOUND);
        }
        return category;
    }

    private static void checkParent(Category parent) {
        if (parent == null) {
            throw ApiException.invalid(FieldMessage.CATEGORY_NOT_FOUND.on("parentId"));
        }
        if (parent.getParentId() != null) {
            throw new ApiException(ErrorCode.CATEGORY_DEPTH_EXCEEDED);
        }
    }

    private void checkName(Long parentId, String name, Long exceptId) {
        if (categories.nameExists(parentId, name, exceptId)) {
            throw new ApiException(ErrorCode.CATEGORY_NAME_EXISTS);
        }
    }
}
