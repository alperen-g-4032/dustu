package com.dustu.store.repository;

import com.dustu.store.entity.Store;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface StoreRepository extends JpaRepository<Store, Long> {

    Page<Store> findByOwnerId(long ownerId, Pageable pageable);

    Optional<Store> findByIdAndOwnerId(long id, long ownerId);

    /** Satırı işlem bitene kadar kilitler, böylece aynı anda verilen yönetici kararı ezilmez. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Store s where s.id = :id and s.ownerId = :ownerId")
    Optional<Store> findOwnForUpdate(long id, long ownerId);
}
