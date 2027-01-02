package com.dustu.product.service;

import com.dustu.common.error.ApiException;
import com.dustu.common.error.ErrorCode;
import com.dustu.common.search.TextSearch;
import com.dustu.common.web.PageResponse;
import com.dustu.product.dto.ProductPatch;
import com.dustu.product.dto.ProductRequest;
import com.dustu.product.dto.SellerProductFilter;
import com.dustu.product.dto.SellerProductResponse;
import com.dustu.product.entity.Product;
import com.dustu.product.repository.ProductRepository;
import com.dustu.store.service.StoreLookup;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Satıcının kendi ürünleri (G-17). Başkasının ürünü yokmuş gibi davranır. */
@Service
public class SellerProductService {

    private final ProductRepository products;
    private final CategoryService categories;
    private final StoreLookup stores;

    SellerProductService(ProductRepository products, CategoryService categories, StoreLookup stores) {
        this.products = products;
        this.categories = categories;
        this.stores = stores;
    }

    @Transactional
    public SellerProductResponse create(long sellerId, ProductRequest request) {
        if (!stores.hasApprovedStore(sellerId)) {
            throw new ApiException(ErrorCode.NO_APPROVED_STORE);
        }
        Product product = new Product(
                sellerId, categories.getUsable(request.categoryId()), request.name(), request.unit());
        product.setDescription(request.description());
        product.setBrand(request.brand());
        return SellerProductResponse.from(products.save(product));
    }

    @Transactional(readOnly = true)
    public PageResponse<SellerProductResponse> list(long sellerId, SellerProductFilter filter) {
        return PageResponse.of(products.searchOwn(sellerId, TextSearch.pattern(filter.q()), filter.categoryId(),
                filter.isActive(), filter.toPageable(Sort.by("id").descending())).map(SellerProductResponse::from));
    }

    @Transactional(readOnly = true)
    public SellerProductResponse get(long sellerId, long id) {
        return SellerProductResponse.from(products.findByIdAndSellerId(id, sellerId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND)));
    }

    /** Kategori yalnızca değişiyorsa denetlenir; kategorisi sonradan kapanan ürün düzenlenebilir. */
    @Transactional
    public SellerProductResponse update(long sellerId, long id, ProductPatch patch) {
        Product product = lock(sellerId, id);
        patch.categoryId().ifPresent(categoryId -> {
            if (!categoryId.equals(product.getCategory().getId())) {
                product.setCategory(categories.getUsable(categoryId));
            }
        });
        patch.name().ifPresent(product::setName);
        patch.description().ifPresent(product::setDescription);
        patch.brand().ifPresent(product::setBrand);
        patch.unit().ifPresent(product::setUnit);
        patch.isActive().ifPresent(product::setActive);
        return SellerProductResponse.from(product);
    }

    @Transactional
    public void delete(long sellerId, long id) {
        products.delete(lock(sellerId, id));
    }

    private Product lock(long sellerId, long id) {
        return products.findOwnForUpdate(id, sellerId).orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
    }
}
