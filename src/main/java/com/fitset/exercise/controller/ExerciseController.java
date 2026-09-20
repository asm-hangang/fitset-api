package com.fitset.exercise.controller;

import com.fitset.common.dto.ListApiResponse;
import com.fitset.exercise.dto.EquipmentResponse;
import com.fitset.exercise.dto.ExerciseDetailResponse;
import com.fitset.exercise.dto.ExerciseResponse;
import com.fitset.exercise.dto.MuscleResponse;
import com.fitset.exercise.service.EquipmentService;
import com.fitset.exercise.service.ExerciseService;
import com.fitset.exercise.service.MuscleService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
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
        return ListApiResponse.of(exerciseService.getExercises());
    }

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping(path = "/exercises/{exerciseId}", version = "1")
    public ExerciseDetailResponse getExercise(@PathVariable UUID exerciseId) {
        return exerciseService.getExercise(exerciseId);
    }

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping(path = "/muscles", version = "1")
    public ListApiResponse<MuscleResponse> getMuscles() {
        return ListApiResponse.of(muscleService.getMuscles());
    }

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping(path = "/equipments", version = "1")
    public ListApiResponse<EquipmentResponse> getEquipments() {
        return ListApiResponse.of(equipmentService.getEquipments());
    }
}
