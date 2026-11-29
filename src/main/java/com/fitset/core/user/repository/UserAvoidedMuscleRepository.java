package com.fitset.core.user.repository;

import com.fitset.core.user.domain.UserAvoidedMuscle;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserAvoidedMuscleRepository extends JpaRepository<UserAvoidedMuscle, UUID> {

    List<UserAvoidedMuscle> findAllByUserId(UUID userId);

    @Modifying
    @Query("delete from UserAvoidedMuscle m where m.userId = :userId")
    void deleteAllByUserId(@Param("userId") UUID userId);
}
