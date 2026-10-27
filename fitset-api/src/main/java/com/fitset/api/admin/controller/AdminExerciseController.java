package com.fitset.api.admin.controller;

import com.fitset.api.admin.controller.dto.UpdateEquipmentRequest;
import com.fitset.api.admin.controller.dto.UpdateExerciseRequest;
import com.fitset.api.admin.controller.dto.UpdateMuscleRequest;
import com.fitset.api.exercise.usecase.AdminGetMusclesUseCase;
import com.fitset.api.exercise.usecase.AdminUpdateEquipmentThumbnailUseCase;
import com.fitset.api.exercise.usecase.AdminUpdateEquipmentUseCase;
import com.fitset.api.exercise.usecase.AdminUpdateExerciseThumbnailUseCase;
import com.fitset.api.exercise.usecase.AdminUpdateExerciseUseCase;
import com.fitset.api.exercise.usecase.AdminUpdateMuscleThumbnailUseCase;
import com.fitset.api.exercise.usecase.AdminUpdateMuscleUseCase;
import com.fitset.api.exercise.usecase.GetEquipmentsUseCase;
import com.fitset.api.exercise.usecase.GetExerciseUseCase;
import com.fitset.api.exercise.usecase.GetExercisesUseCase;
import jakarta.validation.Valid;
import java.io.IOException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiredArgsConstructor
public class AdminExerciseController {

    private final GetEquipmentsUseCase getEquipmentsUseCase;
    private final AdminUpdateEquipmentUseCase adminUpdateEquipmentUseCase;
    private final AdminUpdateEquipmentThumbnailUseCase adminUpdateEquipmentThumbnailUseCase;
    private final AdminGetMusclesUseCase adminGetMusclesUseCase;
    private final AdminUpdateMuscleUseCase adminUpdateMuscleUseCase;
    private final AdminUpdateMuscleThumbnailUseCase adminUpdateMuscleThumbnailUseCase;
    private final GetExercisesUseCase getExercisesUseCase;
    private final GetExerciseUseCase getExerciseUseCase;
    private final AdminUpdateExerciseUseCase adminUpdateExerciseUseCase;
    private final AdminUpdateExerciseThumbnailUseCase adminUpdateExerciseThumbnailUseCase;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/equipments")
    public GetEquipmentsUseCase.Output getEquipments() {
        return getEquipmentsUseCase.execute();
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/api/v1/admin/equipments/{equipmentId}")
    public void updateEquipment(@PathVariable UUID equipmentId, @Valid @RequestBody UpdateEquipmentRequest request) {
        adminUpdateEquipmentUseCase.execute(request.toInput(equipmentId));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping(value = "/api/v1/admin/equipments/{equipmentId}/thumbnail", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public void updateEquipmentThumbnail(@PathVariable UUID equipmentId, @RequestPart MultipartFile file)
            throws IOException {
        adminUpdateEquipmentThumbnailUseCase.execute(
                new AdminUpdateEquipmentThumbnailUseCase.Input(equipmentId, file.getContentType(), file.getBytes()));
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/muscles")
    public AdminGetMusclesUseCase.Output getMuscles() {
        return adminGetMusclesUseCase.execute();
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/api/v1/admin/muscles/{muscleId}")
    public void updateMuscle(@PathVariable UUID muscleId, @Valid @RequestBody UpdateMuscleRequest request) {
        adminUpdateMuscleUseCase.execute(request.toInput(muscleId));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping(value = "/api/v1/admin/muscles/{muscleId}/thumbnail", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public void updateMuscleThumbnail(@PathVariable UUID muscleId, @RequestPart MultipartFile file) throws IOException {
        adminUpdateMuscleThumbnailUseCase.execute(
                new AdminUpdateMuscleThumbnailUseCase.Input(muscleId, file.getContentType(), file.getBytes()));
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/exercises")
    public GetExercisesUseCase.Output getExercises() {
        return getExercisesUseCase.execute();
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/exercises/{exerciseId}")
    public GetExerciseUseCase.Output getExercise(@PathVariable UUID exerciseId) {
        return getExerciseUseCase.execute(new GetExerciseUseCase.Input(exerciseId));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/api/v1/admin/exercises/{exerciseId}")
    public void updateExercise(@PathVariable UUID exerciseId, @Valid @RequestBody UpdateExerciseRequest request) {
        adminUpdateExerciseUseCase.execute(request.toInput(exerciseId));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping(value = "/api/v1/admin/exercises/{exerciseId}/thumbnail", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public void updateExerciseThumbnail(@PathVariable UUID exerciseId, @RequestPart MultipartFile file)
            throws IOException {
        adminUpdateExerciseThumbnailUseCase.execute(
                new AdminUpdateExerciseThumbnailUseCase.Input(exerciseId, file.getContentType(), file.getBytes()));
    }
}
