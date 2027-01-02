package com.dustu.product.repository;

import com.dustu.common.search.TextSearch;
import com.dustu.product.entity.Product;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface ProductRepository extends JpaRepository<Product, Long> {

    String OWN_PRODUCTS = """
            where p.sellerId = :sellerId
              and (:categoryId is null or c.id = :categoryId or c.parentId = :categoryId)
              and (:active is null or p.active = :active)
              and (""" + TextSearch.FIELD + "p.name" + TextSearch.MATCHES_Q
            + " or " + TextSearch.FIELD + "p.brand" + TextSearch.MATCHES_Q + ")";

    /** @param q {@link TextSearch#pattern} sonucu */
    @Query(value = "select p from Product p join fetch p.category c " + OWN_PRODUCTS,
            countQuery = "select count(p) from Product p join p.category c " + OWN_PRODUCTS)
    Page<Product> searchOwn(long sellerId, String q, Long categoryId, Boolean active, Pageable pageable);

    Optional<Product> findByIdAndSellerId(long id, long sellerId);

    /** Satırı işlem bitene kadar kilitler. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.id = :id and p.sellerId = :sellerId")
    Optional<Product> findOwnForUpdate(long id, long sellerId);
}
