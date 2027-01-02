package com.dustu.store.repository;

import com.dustu.store.entity.ApplicationStatus;
import com.dustu.store.entity.StoreApplication;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface StoreApplicationRepository extends JpaRepository<StoreApplication, Long> {

    boolean existsByStoreIdAndStatus(long storeId, ApplicationStatus status);

    /** Her mağazanın son başvurusu. */
    @Query("""
            select a from StoreApplication a
            where a.id in (select max(b.id) from StoreApplication b where b.store.id in :storeIds group by b.store.id)""")
    List<StoreApplication> findLast(Collection<Long> storeIds);
}
