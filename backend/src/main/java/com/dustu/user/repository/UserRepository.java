package com.dustu.user.repository;

import com.dustu.role.entity.RoleName;
import com.dustu.user.entity.User;
import com.dustu.user.entity.UserStatus;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    /** Satırı işlem bitene kadar kilitler. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :id")
    Optional<User> findByIdForUpdate(long id);

    @Query("select u.status from User u where u.id = :id")
    Optional<UserStatus> findStatus(long id);

    @Query("select distinct p.code from User u join u.roles r join r.permissions p where u.id = :id")
    Set<String> findPermissionCodes(long id);

    @Query("select count(u) > 0 from User u join u.roles r where r.name = :role and u.status = :status")
    boolean existsByRoleAndStatus(RoleName role, UserStatus status);
}
