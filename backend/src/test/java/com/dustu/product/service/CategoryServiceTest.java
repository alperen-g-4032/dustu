package com.dustu.product.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.dustu.common.error.ApiException;
import com.dustu.common.error.ErrorCode;
import com.dustu.common.web.Patch;
import com.dustu.product.dto.CategoryPatch;
import com.dustu.product.dto.CategoryRequest;
import com.dustu.product.entity.Category;
import com.dustu.product.repository.CategoryRepository;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class CategoryServiceTest {

    private final CategoryRepository categories = mock(CategoryRepository.class);
    private final CategoryService service = new CategoryService(categories);
    private final Category food = category(1, null);
    private final Category milk = category(2, 1L);
    private final Category clothes = category(3, null);

    private static Category category(long id, Long parentId) {
        Category category = new Category("Ad " + id, null, parentId);
        ReflectionTestUtils.setField(category, "id", id);
        return category;
    }

    private static CategoryPatch moveTo(Long parentId) {
        return new CategoryPatch(Patch.absent(), Patch.absent(), Patch.of(parentId), Patch.absent());
    }

    private static void expectError(ErrorCode code, Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(ApiException.class, ex -> assertThat(ex.code()).isEqualTo(code));
    }

    @Test
    @DisplayName("K-12: seviye, aynı addan önce denetlenir")
    void checksDepthBeforeName() {
        when(categories.findAllForUpdate(Set.of(2L))).thenReturn(List.of(milk));
        when(categories.nameExists(any(), anyString(), any())).thenReturn(true);

        expectError(ErrorCode.CATEGORY_DEPTH_EXCEEDED, () -> service.create(new CategoryRequest("Peynir", null, 2L)));
        expectError(ErrorCode.CATEGORY_NAME_EXISTS, () -> service.create(new CategoryRequest("Gıda", null, null)));
        verify(categories, never()).save(any());
    }

    @Test
    @DisplayName("K-12: kendisi üst kategori seçilemez, altı olan kategori taşınamaz")
    void rejectsThirdLevelOnMove() {
        when(categories.findAllForUpdate(Set.of(1L))).thenReturn(List.of(food));
        when(categories.findAllForUpdate(Set.of(1L, 3L))).thenReturn(List.of(food, clothes));
        when(categories.existsByParentId(1)).thenReturn(true);

        expectError(ErrorCode.CATEGORY_DEPTH_EXCEEDED, () -> service.update(1, moveTo(1L)));
        expectError(ErrorCode.CATEGORY_DEPTH_EXCEEDED, () -> service.update(1, moveTo(3L)));
        assertThat(food.getParentId()).isNull();

        assertThat(service.update(3, moveTo(1L)).parentId()).isEqualTo(1);
    }

    @Test
    @DisplayName("Olmayan kategori 404, olmayan üst kategori alan hatası verir")
    void distinguishesMissingCategories() {
        when(categories.findAllForUpdate(Set.of(3L, 9L))).thenReturn(List.of(clothes));

        expectError(ErrorCode.NOT_FOUND, () -> service.update(9, moveTo(3L)));
        expectError(ErrorCode.VALIDATION_ERROR, () -> service.update(3, moveTo(9L)));
    }
}
