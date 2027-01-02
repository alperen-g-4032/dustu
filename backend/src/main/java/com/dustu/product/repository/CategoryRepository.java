package com.dustu.product.repository;

import com.dustu.product.entity.Category;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    /** Adlar Türkçe alfabeye göre sıralanır. */
    @Query("select c from Category c order by collate(c.name as `tr-x-icu`), c.id")
    List<Category> findAllByName();

    @Query("select c from Category c where c.parentId = :parentId order by collate(c.name as `tr-x-icu`), c.id")
    List<Category> findChildrenByName(long parentId);

    /** Satırları hep aynı sırayla kilitler, böylece iki işlem birbirini sonsuza kadar beklemez. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Category c where c.id in :ids order by c.id")
    List<Category> findAllForUpdate(Collection<Long> ids);

    /** Ürün kaydedilene kadar kategorinin silinmesini ve kapatılmasını bekletir. */
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select c from Category c where c.id = :id")
    Optional<Category> findByIdForShare(long id);

    boolean existsByParentId(long parentId);

    /** @param exceptId değiştirilen kategorinin kendisi, yeni kategoride {@code null} */
    @Query("""
            select count(c) > 0 from Category c
            where c.name = :name
              and (c.parentId = :parentId or (:parentId is null and c.parentId is null))
              and (:exceptId is null or c.id <> :exceptId)""")
    boolean nameExists(Long parentId, String name, Long exceptId);

    @Query(value = "SELECT EXISTS (SELECT 1 FROM products WHERE category_id = :id)", nativeQuery = true)
    boolean hasProducts(long id);
}
