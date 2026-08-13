package com.fitset.exercise;

import com.fitset.exercise.equipment.Equipment;
import com.fitset.exercise.equipment.EquipmentReader;
import com.fitset.exercise.muscle.Muscle;
import com.fitset.exercise.muscle.MuscleReader;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;
import org.springframework.transaction.annotation.Transactional;

@Service
@Validated
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ExerciseQueryService {

    private final ExerciseReader exerciseReader;
    private final MuscleReader muscleReader;
    private final EquipmentReader equipmentReader;
    private final MediaUrlFactory mediaUrlFactory;

    public List<ExerciseResponse> getExercises() {
        List<Exercise> exercises = exerciseReader.readAllWithMuscles();
        Map<UUID, Muscle> muscles = muscleReader.readAllByIds(muscleIdsOf(exercises));
        Map<UUID, Equipment> equipments = equipmentReader.readAllByIds(equipmentIdsOf(exercises));

        return exercises.stream()
                .map(exercise -> ExerciseResponse.from(exercise, muscles, equipments, mediaUrlFactory))
                .toList();
    }

    public ExerciseDetailResponse getExercise(UUID exerciseId) {
        Exercise exercise = exerciseReader.read(exerciseId);
        Map<UUID, Muscle> muscles = muscleReader.readAllByIds(exercise.muscleIds());
        Map<UUID, Equipment> equipments = equipmentReader.readAllByIds(Set.of(exercise.getEquipmentId()));

        return ExerciseDetailResponse.from(exercise, muscles, equipments, mediaUrlFactory);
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
