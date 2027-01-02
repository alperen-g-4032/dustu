package com.dustu.store.repository;

import com.dustu.common.search.TextSearch;
import com.dustu.store.entity.Store;
import com.dustu.store.entity.StoreStatus;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface StoreRepository extends JpaRepository<Store, Long> {

    Page<Store> findByOwnerId(long ownerId, Pageable pageable);

    boolean existsByOwnerIdAndStatus(long ownerId, StoreStatus status);

    Optional<Store> findByIdAndOwnerId(long id, long ownerId);

    /** Satırı işlem bitene kadar kilitler, böylece aynı anda verilen yönetici kararı ezilmez. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Store s where s.id = :id and s.ownerId = :ownerId")
    Optional<Store> findOwnForUpdate(long id, long ownerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Store s where s.id = :id")
    Optional<Store> findByIdForUpdate(long id);

    /** @param q {@link TextSearch#pattern} sonucu */
    @Query("select s from Store s where (:status is null or s.status = :status) and "
            + TextSearch.FIELD + "s.name" + TextSearch.MATCHES_Q)
    Page<Store> search(String q, StoreStatus status, Pageable pageable);
}
