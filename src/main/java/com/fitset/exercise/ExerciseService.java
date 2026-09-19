package com.fitset.exercise;

import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.dto.ExerciseDetailResponse;
import com.fitset.exercise.dto.ExerciseResponse;
import com.fitset.exercise.dto.SimilarExerciseResponse;
import com.fitset.exercise.equipment.EquipmentReader;
import com.fitset.exercise.equipment.domain.Equipment;
import com.fitset.exercise.muscle.MuscleReader;
import com.fitset.exercise.muscle.domain.Muscle;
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

    // 다른 도메인이 기록에 종목 실물을 붙일 때 쓴다. 없는 종목이면 여기서 EXERCISE_NOT_FOUND 로 끊긴다.
    public List<Exercise> readExercises(Set<UUID> exerciseIds) {
        return exerciseReader.readAllByIds(exerciseIds);
    }

    public ExerciseDetailResponse getExercise(UUID exerciseId) {
        Exercise exercise = exerciseReader.read(exerciseId);
        Map<UUID, Muscle> muscles = muscleReader.readAllByIds(exercise.muscleIds());
        Equipment equipment = equipmentReader.read(exercise.getEquipmentId());

        return toDetailResponse(exercise, muscles, equipment);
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
                equipment,
                mediaUrlFactory.url(exercise.getThumbnailKey()),
                mediaUrlFactory.url(exercise.getVideoKey()),
                mediaUrlFactory.url(equipment.getThumbnailKey()));
    }

    private ExerciseDetailResponse toDetailResponse(
            Exercise exercise,
            Map<UUID, Muscle> muscles,
            Equipment equipment
    ) {
        return ExerciseDetailResponse.from(
                exercise,
                muscles,
                equipment,
                mediaUrlFactory.url(exercise.getThumbnailKey()),
                mediaUrlFactory.url(exercise.getVideoKey()),
                mediaUrlFactory.url(equipment.getThumbnailKey()));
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
