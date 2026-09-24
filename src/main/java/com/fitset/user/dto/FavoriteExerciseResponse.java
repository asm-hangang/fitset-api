package com.fitset.user.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.exercise.domain.Exercise;
import com.fitset.user.domain.UserFavoriteExercise;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record FavoriteExerciseResponse(
        UUID exerciseId,
        String name,
        Instant favoritedAt
) {

    public static List<FavoriteExerciseResponse> ofAll(List<UserFavoriteExercise> favorites, List<Exercise> exercises) {
        Map<UUID, Exercise> exerciseById = exercises.stream().collect(toMap(Exercise::getId, identity()));

        return favorites.stream()
                .map(favorite -> new FavoriteExerciseResponse(
                        favorite.getExerciseId(),
                        exerciseById.get(favorite.getExerciseId()).getName(),
                        favorite.getCreatedAt()))
                .toList();
    }
}
