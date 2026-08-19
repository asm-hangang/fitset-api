package com.fitset.exercise.service;

import com.fitset.exercise.domain.Equipment;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.MediaAsset;
import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.dto.ExerciseDetailResponse;
import com.fitset.exercise.dto.ExerciseResponse;
import com.fitset.exercise.dto.SimilarExerciseResponse;
import com.fitset.exercise.implement.EquipmentReader;
import com.fitset.exercise.implement.ExerciseReader;
import com.fitset.exercise.implement.MediaUrlFactory;
import com.fitset.exercise.implement.MuscleReader;
import com.fitset.exercise.implement.SimilarExerciseFinder;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ExerciseService {

    private static final int MAX_SIMILAR_EXERCISES = 20;

    private final ExerciseReader exerciseReader;
    private final MuscleReader muscleReader;
    private final EquipmentReader equipmentReader;
    private final SimilarExerciseFinder similarExerciseFinder;
    private final MediaUrlFactory mediaUrlFactory;

    public List<ExerciseResponse> getExercises() {
        List<Exercise> exercises = exerciseReader.readAllWithMuscles();
        Map<UUID, Muscle> muscles = muscleReader.readAllByIds(muscleIdsOf(exercises));
        Map<UUID, Equipment> equipments = equipmentReader.readAllByIds(equipmentIdsOf(exercises));

        return exercises.stream()
                .map(exercise -> toResponse(exercise, muscles, equipments.get(exercise.getEquipmentId())))
                .toList();
    }

    public ExerciseDetailResponse getExercise(UUID exerciseId) {
        Exercise exercise = exerciseReader.read(exerciseId);
        Map<UUID, Muscle> muscles = muscleReader.readAllByIds(exercise.muscleIds());
        Map<UUID, Equipment> equipments = equipmentReader.readAllByIds(Set.of(exercise.getEquipmentId()));

        return toDetailResponse(exercise, muscles, equipments.get(exercise.getEquipmentId()));
    }

    public List<SimilarExerciseResponse> getSimilarExercises(UUID exerciseId, int limit) {
        Exercise target = exerciseReader.read(exerciseId);
        List<Exercise> candidates = exerciseReader.readAllWithMuscles();

        return similarExerciseFinder.find(target, candidates, Math.clamp(limit, 1, MAX_SIMILAR_EXERCISES)).stream()
                .map(similar -> SimilarExerciseResponse.from(similar.exercise()))
                .toList();
    }

    private ExerciseResponse toResponse(Exercise exercise, Map<UUID, Muscle> muscles, Equipment equipment) {
        return ExerciseResponse.from(
                exercise,
                muscles,
                ExerciseResponse.InnerEquipmentResponse.from(equipment, equipmentThumbnailUrl(equipment)),
                mediaUrlFactory.url(MediaAsset.EXERCISE_THUMBNAIL, exercise.getSlug()),
                mediaUrlFactory.url(MediaAsset.EXERCISE_VIDEO, exercise.getSlug()));
    }

    private ExerciseDetailResponse toDetailResponse(
            Exercise exercise,
            Map<UUID, Muscle> muscles,
            Equipment equipment
    ) {
        return ExerciseDetailResponse.from(
                exercise,
                muscles,
                ExerciseDetailResponse.InnerEquipmentResponse.from(equipment, equipmentThumbnailUrl(equipment)),
                mediaUrlFactory.url(MediaAsset.EXERCISE_THUMBNAIL, exercise.getSlug()),
                mediaUrlFactory.url(MediaAsset.EXERCISE_VIDEO, exercise.getSlug()));
    }

    private String equipmentThumbnailUrl(Equipment equipment) {
        return mediaUrlFactory.url(MediaAsset.EQUIPMENT_THUMBNAIL, equipment.getSlug());
    }

    private Set<UUID> muscleIdsOf(Collection<Exercise> exercises) {
        return exercises.stream()
                .flatMap(exercise -> exercise.muscleIds().stream())
                .collect(Collectors.toSet());
    }

    private Set<UUID> equipmentIdsOf(Collection<Exercise> exercises) {
        return exercises.stream()
                .map(Exercise::getEquipmentId)
                .collect(Collectors.toSet());
    }
}
