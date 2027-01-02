package com.dustu.product.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.dustu.common.error.ApiException;
import com.dustu.common.error.ErrorCode;
import com.dustu.common.web.Patch;
import com.dustu.product.dto.ProductPatch;
import com.dustu.product.dto.ProductRequest;
import com.dustu.product.entity.Category;
import com.dustu.product.entity.Product;
import com.dustu.product.entity.ProductUnit;
import com.dustu.product.repository.ProductRepository;
import com.dustu.store.service.StoreLookup;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class SellerProductServiceTest {

    private final ProductRepository products = mock(ProductRepository.class);
    private final CategoryService categories = mock(CategoryService.class);
    private final SellerProductService service =
            new SellerProductService(products, categories, mock(StoreLookup.class));

    private static Category category(long id) {
        Category category = new Category("Ad " + id, null, null);
        ReflectionTestUtils.setField(category, "id", id);
        return category;
    }

    private static ProductPatch categoryPatch(long id) {
        return new ProductPatch(Patch.absent(), Patch.of(id), Patch.absent(), Patch.absent(), Patch.absent(),
                Patch.absent());
    }

    @Test
    @DisplayName("K-10: onaylı mağaza yoksa kategoriye bakılmadan reddedilir")
    void checksStoreBeforeCategory() {
        assertThatThrownBy(() -> service.create(1, new ProductRequest("Süt", 9L, null, null, ProductUnit.KG)))
                .isInstanceOfSatisfying(ApiException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.NO_APPROVED_STORE));

        verifyNoInteractions(categories, products);
    }

    @Test
    @DisplayName("Kategori yalnızca değişiyorsa denetlenir")
    void checksOnlyChangedCategory() {
        Product product = new Product(1, category(5), "Süt", ProductUnit.KG);
        ReflectionTestUtils.setField(product, "id", 10L);
        when(products.findOwnForUpdate(10, 1)).thenReturn(Optional.of(product));
        when(categories.getUsable(6)).thenReturn(category(6));

        service.update(1, 10, categoryPatch(5));
        verify(categories, never()).getUsable(anyLong());

        assertThat(service.update(1, 10, categoryPatch(6)).categoryId()).isEqualTo(6);
    }
}
