package com.fitset.api.exercise.controller;

import com.fitset.api.exercise.usecase.GetEquipmentsUseCase;
import com.fitset.api.exercise.usecase.GetExerciseUseCase;
import com.fitset.api.exercise.usecase.GetExercisesUseCase;
import com.fitset.api.exercise.usecase.GetMusclesUseCase;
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

    private final GetExercisesUseCase getExercisesUseCase;
    private final GetExerciseUseCase getExerciseUseCase;
    private final GetMusclesUseCase getMusclesUseCase;
    private final GetEquipmentsUseCase getEquipmentsUseCase;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/exercises")
    public GetExercisesUseCase.Output getExercises() {
        return getExercisesUseCase.execute();
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/exercises/{exerciseId}")
    public GetExerciseUseCase.Output getExercise(@PathVariable UUID exerciseId) {
        return getExerciseUseCase.execute(new GetExerciseUseCase.Input(exerciseId));
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/muscles")
    public GetMusclesUseCase.Output getMuscles() {
        return getMusclesUseCase.execute();
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/equipments")
    public GetEquipmentsUseCase.Output getEquipments() {
        return getEquipmentsUseCase.execute();
    }
}
