package com.dustu.user.repository;

import com.dustu.user.entity.UserLocation;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserLocationRepository extends JpaRepository<UserLocation, Long> {

    List<UserLocation> findByUserIdOrderById(long userId);

    Optional<UserLocation> findByIdAndUserId(long id, long userId);

    Optional<UserLocation> findByUserIdAndDefaultLocationTrue(long userId);

    Optional<UserLocation> findFirstByUserIdOrderById(long userId);
}
