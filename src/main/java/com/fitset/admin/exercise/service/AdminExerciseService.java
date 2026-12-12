package com.fitset.admin.exercise.service;

import com.fitset.admin.exercise.dto.EquipmentListResponse;
import com.fitset.admin.exercise.dto.ExerciseDetailResponse;
import com.fitset.admin.exercise.dto.ExerciseListResponse;
import com.fitset.admin.exercise.dto.MuscleListResponse;
import com.fitset.admin.exercise.dto.UpdateEquipmentRequest;
import com.fitset.admin.exercise.dto.UpdateExerciseRequest;
import com.fitset.admin.exercise.dto.UpdateMuscleRequest;
import com.fitset.core.exercise.domain.EquipmentCategory;
import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.exercise.repository.EquipmentCategoryRepository;
import com.fitset.core.exercise.repository.ExerciseRepository;
import com.fitset.core.exercise.repository.MuscleCategoryRepository;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import com.fitset.global.infra.media.ImageType;
import com.fitset.global.infra.media.MediaProperties;
import com.fitset.global.infra.media.MediaStorage;
import java.util.List;
import java.util.Set;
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
        EquipmentCategory equipment = requireEquipmentCategory(equipmentId);
        equipment.update(request.name(), request.description());

        equipmentCategoryRepository.save(equipment);
    }

    @Transactional
    public void updateEquipmentThumbnail(UUID equipmentId, @Nullable String contentType, byte[] content) {
        EquipmentCategory equipment = requireEquipmentCategory(equipmentId);

        String previousKey = equipment.getThumbnailKey();
        String thumbnailKey = mediaStorage.upload(EQUIPMENT_DIRECTORY, ImageType.fromContentType(contentType), content);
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
        MuscleCategory muscle = requireMuscleCategory(muscleId);
        muscle.update(request.name(), request.description(), request.recoveryHalfLifeHours());

        muscleCategoryRepository.save(muscle);
    }

    @Transactional
    public void updateMuscleThumbnail(UUID muscleId, @Nullable String contentType, byte[] content) {
        MuscleCategory muscle = requireMuscleCategory(muscleId);

        String previousKey = muscle.getThumbnailKey();
        String thumbnailKey = mediaStorage.upload(MUSCLE_DIRECTORY, ImageType.fromContentType(contentType), content);
        muscle.changeThumbnail(thumbnailKey);

        muscleCategoryRepository.save(muscle);
        mediaStorage.delete(previousKey);
    }

    @Transactional(readOnly = true)
    public ExerciseListResponse getExercises() {
        List<Exercise> exercises = exerciseRepository.findAll();
        List<MuscleCategory> muscles = muscleCategoryRepository.findAll();
        List<EquipmentCategory> equipments = equipmentCategoryRepository.findAll();

        return ExerciseListResponse.of(exercises, muscles, equipments, mediaProperties);
    }

    @Transactional(readOnly = true)
    public ExerciseDetailResponse getExercise(UUID exerciseId) {
        Exercise exercise = requireExercise(exerciseId);
        EquipmentCategory equipment = requireEquipmentCategory(exercise.getEquipmentId());

        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByIdIn(exercise.muscleIds());

        return ExerciseDetailResponse.of(exercise, muscles, equipment, mediaProperties);
    }

    @Transactional
    public void updateExercise(UUID exerciseId, UpdateExerciseRequest request) {
        Exercise exercise = requireExercise(exerciseId);

        verifyEquipmentCategoryExists(request.equipmentId());
        verifyMuscleCategoryIds(request.targetMuscleIds());

        exercise.update(request.name(), request.difficulty(), request.equipmentId(), request.toInstructions());

        exercise.replaceMuscles(request.primaryMuscleIds(), request.secondaryMuscleIds());
        exerciseRepository.save(exercise);
    }

    @Transactional
    public void updateExerciseThumbnail(UUID exerciseId, @Nullable String contentType, byte[] content) {
        Exercise exercise = requireExercise(exerciseId);

        String previousKey = exercise.getThumbnailKey();
        String thumbnailKey =
                mediaStorage.upload(EXERCISE_THUMBNAIL_DIRECTORY, ImageType.fromContentType(contentType), content);
        exercise.changeThumbnail(thumbnailKey);

        exerciseRepository.save(exercise);
        mediaStorage.delete(previousKey);
    }

    private Exercise requireExercise(UUID id) {
        return exerciseRepository
                .findById(id)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.EXERCISE_NOT_FOUND));
    }

    private void verifyMuscleCategoryIds(Set<UUID> ids) {
        if (muscleCategoryRepository.countByIdIn(ids) != ids.size()) {
            throw new FitsetClientErrorException(ClientErrorCode.MUSCLE_NOT_FOUND);
        }
    }

    private MuscleCategory requireMuscleCategory(UUID id) {
        return muscleCategoryRepository
                .findById(id)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.MUSCLE_NOT_FOUND));
    }

    private EquipmentCategory requireEquipmentCategory(UUID id) {
        return equipmentCategoryRepository
                .findById(id)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.EQUIPMENT_NOT_FOUND));
    }

    private void verifyEquipmentCategoryExists(UUID id) {
        if (!equipmentCategoryRepository.existsById(id)) {
            throw new FitsetClientErrorException(ClientErrorCode.EQUIPMENT_NOT_FOUND);
        }
    }
}
