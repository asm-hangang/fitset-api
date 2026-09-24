package com.fitset.user.repository;

import com.fitset.user.domain.UserFavoriteExercise;
import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface UserFavoriteExerciseRepository extends Repository<UserFavoriteExercise, UUID> {

    List<UserFavoriteExercise> findAllByUserIdOrderByCreatedAtDescIdDesc(UUID userId);

    boolean existsByUserIdAndExerciseId(UUID userId, UUID exerciseId);

    UserFavoriteExercise save(UserFavoriteExercise favoriteExercise);

    void deleteByUserIdAndExerciseId(UUID userId, UUID exerciseId);

    void deleteAllByUserId(UUID userId);
}
