package com.fitset.admin.exercise.controller;

import com.fitset.admin.exercise.controller.dto.UpdateEquipmentRequest;
import com.fitset.admin.exercise.controller.dto.UpdateExerciseRequest;
import com.fitset.admin.exercise.controller.dto.UpdateMuscleRequest;
import com.fitset.admin.exercise.usecase.AdminGetEquipmentsUseCase;
import com.fitset.admin.exercise.usecase.AdminGetExerciseUseCase;
import com.fitset.admin.exercise.usecase.AdminGetExercisesUseCase;
import com.fitset.admin.exercise.usecase.AdminGetMusclesUseCase;
import com.fitset.admin.exercise.usecase.AdminUpdateEquipmentThumbnailUseCase;
import com.fitset.admin.exercise.usecase.AdminUpdateEquipmentUseCase;
import com.fitset.admin.exercise.usecase.AdminUpdateExerciseThumbnailUseCase;
import com.fitset.admin.exercise.usecase.AdminUpdateExerciseUseCase;
import com.fitset.admin.exercise.usecase.AdminUpdateMuscleThumbnailUseCase;
import com.fitset.admin.exercise.usecase.AdminUpdateMuscleUseCase;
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

    private final AdminGetEquipmentsUseCase adminGetEquipmentsUseCase;
    private final AdminUpdateEquipmentUseCase adminUpdateEquipmentUseCase;
    private final AdminUpdateEquipmentThumbnailUseCase adminUpdateEquipmentThumbnailUseCase;
    private final AdminGetMusclesUseCase adminGetMusclesUseCase;
    private final AdminUpdateMuscleUseCase adminUpdateMuscleUseCase;
    private final AdminUpdateMuscleThumbnailUseCase adminUpdateMuscleThumbnailUseCase;
    private final AdminGetExercisesUseCase adminGetExercisesUseCase;
    private final AdminGetExerciseUseCase adminGetExerciseUseCase;
    private final AdminUpdateExerciseUseCase adminUpdateExerciseUseCase;
    private final AdminUpdateExerciseThumbnailUseCase adminUpdateExerciseThumbnailUseCase;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/equipments")
    public AdminGetEquipmentsUseCase.Output getEquipments() {
        return adminGetEquipmentsUseCase.execute();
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
    public AdminGetExercisesUseCase.Output getExercises() {
        return adminGetExercisesUseCase.execute();
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/exercises/{exerciseId}")
    public AdminGetExerciseUseCase.Output getExercise(@PathVariable UUID exerciseId) {
        return adminGetExerciseUseCase.execute(new AdminGetExerciseUseCase.Input(exerciseId));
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
