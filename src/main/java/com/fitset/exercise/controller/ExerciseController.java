package com.fitset.exercise.controller;

import static java.util.stream.Collectors.toSet;

import com.fitset.common.dto.ListApiResponse;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.SimilarExercise;
import com.fitset.exercise.dto.ExerciseDetailResponse;
import com.fitset.exercise.dto.ExerciseResponse;
import com.fitset.exercise.dto.SimilarExerciseResponse;
import com.fitset.exercise.service.EquipmentService;
import com.fitset.exercise.service.ExerciseService;
import com.fitset.exercise.service.MuscleService;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class ExerciseController implements ExerciseApi {

    private final ExerciseService exerciseService;
    private final MuscleService muscleService;
    private final EquipmentService equipmentService;

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping(path = "/exercises", version = "1")
    public ListApiResponse<ExerciseResponse> getExercises() {
        List<Exercise> exercises = exerciseService.getExercises();

        return ListApiResponse.of(ExerciseResponse.of(
                exercises,
                muscleService.getMuscles(muscleIdsOf(exercises)),
                equipmentService.getEquipments(equipmentIdsOf(exercises))));
    }

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping(path = "/exercises/{exerciseId}", version = "1")
    public ExerciseDetailResponse getExercise(@PathVariable UUID exerciseId) {
        Exercise exercise = exerciseService.getExercise(exerciseId);

        return ExerciseDetailResponse.of(
                exercise,
                muscleService.getMuscles(exercise.muscleIds()),
                equipmentService.getEquipment(exercise.equipmentId()));
    }

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping(path = "/exercises/{exerciseId}/similar", version = "1")
    public ListApiResponse<SimilarExerciseResponse> getSimilarExercises(
            @PathVariable UUID exerciseId,
            @RequestParam(defaultValue = "5") int limit
    ) {
        List<SimilarExercise> similar = exerciseService.getSimilarExercises(exerciseId, limit);

        return ListApiResponse.of(similar.stream()
                .map(SimilarExercise::exercise)
                .map(SimilarExerciseResponse::from)
                .toList());
    }

    private Set<UUID> muscleIdsOf(Collection<Exercise> exercises) {
        return exercises.stream().flatMap(exercise -> exercise.muscleIds().stream()).collect(toSet());
    }

    private Set<UUID> equipmentIdsOf(Collection<Exercise> exercises) {
        return exercises.stream().map(Exercise::equipmentId).collect(toSet());
    }
}
