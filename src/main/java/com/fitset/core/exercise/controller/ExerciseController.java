package com.fitset.core.exercise.controller;

import com.fitset.core.exercise.dto.EquipmentListResponse;
import com.fitset.core.exercise.dto.ExerciseDetailResponse;
import com.fitset.core.exercise.dto.ExerciseListResponse;
import com.fitset.core.exercise.dto.MuscleListResponse;
import com.fitset.core.exercise.service.ExerciseService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class ExerciseController {

    private final ExerciseService exerciseService;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/exercises")
    public ExerciseListResponse getExercises() {
        return exerciseService.getExercises();
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/exercises/{exerciseId}")
    public ExerciseDetailResponse getExercise(@PathVariable UUID exerciseId) {
        return exerciseService.getExercise(exerciseId);
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/muscles")
    public MuscleListResponse getMuscles() {
        return exerciseService.getMuscles();
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/equipments")
    public EquipmentListResponse getEquipments() {
        return exerciseService.getEquipments();
    }
}
