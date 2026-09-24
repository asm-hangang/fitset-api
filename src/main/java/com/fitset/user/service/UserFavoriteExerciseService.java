package com.fitset.user.service;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.exercise.repository.ExerciseRepository;
import com.fitset.user.domain.UserFavoriteExercise;
import com.fitset.user.dto.FavoriteExerciseResponse;
import com.fitset.user.repository.UserFavoriteExerciseRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserFavoriteExerciseService {

    private final UserFavoriteExerciseRepository userFavoriteExerciseRepository;
    private final ExerciseRepository exerciseRepository;

    public List<FavoriteExerciseResponse> getFavoriteExercises(UUID loginUserId) {
        List<UserFavoriteExercise> favorites = userFavoriteExerciseRepository.findAllByUserIdOrderByCreatedAtDescIdDesc(loginUserId);

        return FavoriteExerciseResponse.ofAll(
                favorites,
                exerciseRepository.findAllByIdIn(favorites.stream().map(UserFavoriteExercise::getExerciseId).toList()));
    }

    @Transactional
    public void addFavoriteExercise(UUID loginUserId, UUID exerciseId) {
        if (!exerciseRepository.existsById(exerciseId)) {
            throw new FitsetClientErrorException(ClientErrorCode.EXERCISE_NOT_FOUND);
        }
        if (userFavoriteExerciseRepository.existsByUserIdAndExerciseId(loginUserId, exerciseId)) {
            return;
        }

        userFavoriteExerciseRepository.save(new UserFavoriteExercise(loginUserId, exerciseId));
    }

    @Transactional
    public void removeFavoriteExercise(UUID loginUserId, UUID exerciseId) {
        if (!exerciseRepository.existsById(exerciseId)) {
            throw new FitsetClientErrorException(ClientErrorCode.EXERCISE_NOT_FOUND);
        }

        userFavoriteExerciseRepository.deleteByUserIdAndExerciseId(loginUserId, exerciseId);
    }
}
