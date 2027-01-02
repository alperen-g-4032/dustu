package com.dustu.store.repository;

import com.dustu.store.entity.ApplicationStatus;
import com.dustu.store.entity.StoreApplication;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface StoreApplicationRepository extends JpaRepository<StoreApplication, Long> {

    boolean existsByStoreIdAndStatus(long storeId, ApplicationStatus status);

    @Query(value = "select a from StoreApplication a join fetch a.store where :status is null or a.status = :status",
            countQuery = "select count(a) from StoreApplication a where :status is null or a.status = :status")
    Page<StoreApplication> search(ApplicationStatus status, Pageable pageable);

    @Query("select a.store.id from StoreApplication a where a.id = :id")
    Optional<Long> findStoreId(long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from StoreApplication a where a.id = :id")
    Optional<StoreApplication> findByIdForUpdate(long id);

    /** Her mağazanın son başvurusu. */
    @Query("""
            select a from StoreApplication a
            where a.id in (select max(b.id) from StoreApplication b where b.store.id in :storeIds group by b.store.id)""")
    List<StoreApplication> findLast(Collection<Long> storeIds);
}
