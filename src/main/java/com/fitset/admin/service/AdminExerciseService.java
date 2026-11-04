package com.fitset.admin.service;

import com.fitset.admin.dto.EquipmentListResponse;
import com.fitset.admin.dto.ExerciseDetailResponse;
import com.fitset.admin.dto.ExerciseListResponse;
import com.fitset.admin.dto.MuscleListResponse;
import com.fitset.admin.dto.UpdateEquipmentRequest;
import com.fitset.admin.dto.UpdateExerciseRequest;
import com.fitset.admin.dto.UpdateMuscleRequest;
import com.fitset.domain.exercise.Exercise;
import com.fitset.domain.exercise.ExerciseMuscleRepository;
import com.fitset.domain.exercise.ExerciseMuscles;
import com.fitset.domain.exercise.ExerciseRepository;
import com.fitset.domain.exercise.ImageType;
import com.fitset.domain.exercise.equipment.EquipmentCategory;
import com.fitset.domain.exercise.equipment.EquipmentCategoryRepository;
import com.fitset.domain.exercise.muscle.MuscleCategory;
import com.fitset.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.global.infra.media.MediaProperties;
import com.fitset.global.infra.media.MediaStorage;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminExerciseService {

    private static final String EQUIPMENT_DIRECTORY = "equipments";
    private static final String MUSCLE_DIRECTORY = "muscles";
    private static final String EXERCISE_THUMBNAIL_DIRECTORY = "thumbnails";

    private final ExerciseRepository exerciseRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;
    private final EquipmentCategoryRepository equipmentCategoryRepository;
    private final MediaProperties mediaProperties;
    private final MediaStorage mediaStorage;

    @Transactional(readOnly = true)
    public EquipmentListResponse getEquipments() {
        List<EquipmentCategory> equipments = equipmentCategoryRepository.findAll();

        return EquipmentListResponse.of(equipments, mediaProperties);
    }

    @Transactional
    public void updateEquipment(UUID equipmentId, UpdateEquipmentRequest request) {
        EquipmentCategory equipment = equipmentCategoryRepository.getById(equipmentId);
        equipment.update(request.name(), request.description());

        equipmentCategoryRepository.save(equipment);
    }

    @Transactional
    public void updateEquipmentThumbnail(UUID equipmentId, @Nullable String contentType, byte[] content) {
        EquipmentCategory equipment = equipmentCategoryRepository.getById(equipmentId);

        String previousKey = equipment.getThumbnailKey();
        String thumbnailKey = mediaStorage.upload(
                EQUIPMENT_DIRECTORY, ImageType.fromContentType(contentType), content);
        equipment.changeThumbnail(thumbnailKey);

        equipmentCategoryRepository.save(equipment);
        mediaStorage.delete(previousKey);
    }

    @Transactional(readOnly = true)
    public MuscleListResponse getMuscles() {
        List<MuscleCategory> muscles = muscleCategoryRepository.findAll();

        return MuscleListResponse.of(muscles, mediaProperties);
    }

    @Transactional
    public void updateMuscle(UUID muscleId, UpdateMuscleRequest request) {
        MuscleCategory muscle = muscleCategoryRepository.getById(muscleId);
        muscle.update(request.name(), request.description(), request.recoveryHalfLifeHours());

        muscleCategoryRepository.save(muscle);
    }

    @Transactional
    public void updateMuscleThumbnail(UUID muscleId, @Nullable String contentType, byte[] content) {
        MuscleCategory muscle = muscleCategoryRepository.getById(muscleId);

        String previousKey = muscle.getThumbnailKey();
        String thumbnailKey = mediaStorage.upload(MUSCLE_DIRECTORY, ImageType.fromContentType(contentType), content);
        muscle.changeThumbnail(thumbnailKey);

        muscleCategoryRepository.save(muscle);
        mediaStorage.delete(previousKey);
    }

    @Transactional(readOnly = true)
    public ExerciseListResponse getExercises() {
        List<Exercise> exercises = exerciseRepository.findAll();
        ExerciseMuscles exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(exerciseIdsOf(exercises));
        List<MuscleCategory> muscles = muscleCategoryRepository.findAll();
        List<EquipmentCategory> equipments = equipmentCategoryRepository.findAll();

        return ExerciseListResponse.of(exercises, exerciseMuscles, muscles, equipments, mediaProperties);
    }

    @Transactional(readOnly = true)
    public ExerciseDetailResponse getExercise(UUID exerciseId) {
        Exercise exercise = exerciseRepository.getById(exerciseId);
        EquipmentCategory equipment = equipmentCategoryRepository.getById(exercise.getEquipmentId());

        ExerciseMuscles exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(List.of(exerciseId));
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByIdIn(exerciseMuscles.muscleIds());

        return ExerciseDetailResponse.of(exercise, exerciseMuscles, muscles, equipment, mediaProperties);
    }

    @Transactional
    public void updateExercise(UUID exerciseId, UpdateExerciseRequest request) {
        Exercise exercise = exerciseRepository.getById(exerciseId);

        equipmentCategoryRepository.verifyExistsById(request.equipmentId());
        muscleCategoryRepository.verifyAllExistByIdIn(request.targetMuscleIds());

        ExerciseMuscles exerciseMuscles = ExerciseMuscles.of(
                exerciseId, request.primaryMuscleIds(), request.secondaryMuscleIds());
        exercise.update(request.name(), request.difficulty(), request.equipmentId(), request.toInstructions());

        exerciseRepository.save(exercise);
        exerciseMuscleRepository.deleteAllByExerciseId(exerciseId);
        exerciseMuscleRepository.saveAll(exerciseMuscles);
    }

    @Transactional
    public void updateExerciseThumbnail(UUID exerciseId, @Nullable String contentType, byte[] content) {
        Exercise exercise = exerciseRepository.getById(exerciseId);

        String previousKey = exercise.getThumbnailKey();
        String thumbnailKey = mediaStorage.upload(
                EXERCISE_THUMBNAIL_DIRECTORY, ImageType.fromContentType(contentType), content);
        exercise.changeThumbnail(thumbnailKey);

        exerciseRepository.save(exercise);
        mediaStorage.delete(previousKey);
    }

    private List<UUID> exerciseIdsOf(List<Exercise> exercises) {
        return exercises.stream().map(Exercise::getId).toList();
    }
}
