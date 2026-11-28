package com.fitset.admin.exercise.controller;

import com.fitset.admin.exercise.dto.EquipmentListResponse;
import com.fitset.admin.exercise.dto.ExerciseDetailResponse;
import com.fitset.admin.exercise.dto.ExerciseListResponse;
import com.fitset.admin.exercise.dto.MuscleListResponse;
import com.fitset.admin.exercise.dto.UpdateEquipmentRequest;
import com.fitset.admin.exercise.dto.UpdateExerciseRequest;
import com.fitset.admin.exercise.dto.UpdateMuscleRequest;
import com.fitset.admin.exercise.service.AdminExerciseService;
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

    private final AdminExerciseService adminExerciseService;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/equipments")
    public EquipmentListResponse getEquipments() {
        return adminExerciseService.getEquipments();
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/api/v1/admin/equipments/{equipmentId}")
    public void updateEquipment(@PathVariable UUID equipmentId, @Valid @RequestBody UpdateEquipmentRequest request) {
        adminExerciseService.updateEquipment(equipmentId, request);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping(
            value = "/api/v1/admin/equipments/{equipmentId}/thumbnail",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public void updateEquipmentThumbnail(@PathVariable UUID equipmentId, @RequestPart MultipartFile file)
            throws IOException {
        adminExerciseService.updateEquipmentThumbnail(equipmentId, file.getContentType(), file.getBytes());
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/muscles")
    public MuscleListResponse getMuscles() {
        return adminExerciseService.getMuscles();
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/api/v1/admin/muscles/{muscleId}")
    public void updateMuscle(@PathVariable UUID muscleId, @Valid @RequestBody UpdateMuscleRequest request) {
        adminExerciseService.updateMuscle(muscleId, request);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping(value = "/api/v1/admin/muscles/{muscleId}/thumbnail", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public void updateMuscleThumbnail(@PathVariable UUID muscleId, @RequestPart MultipartFile file) throws IOException {
        adminExerciseService.updateMuscleThumbnail(muscleId, file.getContentType(), file.getBytes());
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/exercises")
    public ExerciseListResponse getExercises() {
        return adminExerciseService.getExercises();
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/exercises/{exerciseId}")
    public ExerciseDetailResponse getExercise(@PathVariable UUID exerciseId) {
        return adminExerciseService.getExercise(exerciseId);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/api/v1/admin/exercises/{exerciseId}")
    public void updateExercise(@PathVariable UUID exerciseId, @Valid @RequestBody UpdateExerciseRequest request) {
        adminExerciseService.updateExercise(exerciseId, request);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping(
            value = "/api/v1/admin/exercises/{exerciseId}/thumbnail",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public void updateExerciseThumbnail(@PathVariable UUID exerciseId, @RequestPart MultipartFile file)
            throws IOException {
        adminExerciseService.updateExerciseThumbnail(exerciseId, file.getContentType(), file.getBytes());
    }
}
