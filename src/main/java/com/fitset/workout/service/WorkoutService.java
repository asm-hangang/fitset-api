package com.fitset.workout.service;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.exercise.repository.ExerciseRepository;
import com.fitset.social.component.FeedDeleter;
import com.fitset.social.repository.FeedRepository;
import com.fitset.user.repository.UserProfileRepository;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.dto.CreateWorkoutRequest;
import com.fitset.workout.dto.UpdateWorkoutRequest;
import com.fitset.workout.repository.WorkoutHeartRateRepository;
import com.fitset.workout.repository.WorkoutRepository;
import com.fitset.workouttemplate.repository.WorkoutTemplateRepository;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class WorkoutService {

    private final WorkoutRepository workoutRepository;
    private final WorkoutHeartRateRepository workoutHeartRateRepository;
    private final ExerciseRepository exerciseRepository;
    private final WorkoutTemplateRepository workoutTemplateRepository;
    private final UserProfileRepository userProfileRepository;
    private final FeedRepository feedRepository;
    private final FeedDeleter feedDeleter;

    @Transactional(readOnly = true)
    public Optional<UUID> findWorkoutId(UUID loginUserId, UUID clientId) {
        Optional<Workout> found = workoutRepository.findByUserIdAndClientId(loginUserId, clientId);
        found.ifPresent(Workout::verifyNotDeleted);

        return found.map(Workout::getId);
    }

    public UUID createWorkout(UUID loginUserId, CreateWorkoutRequest request) {
        if (!userProfileRepository.existsByUserId(loginUserId)) {
            throw new FitsetClientErrorException(ClientErrorCode.PROFILE_NOT_FOUND);
        }
        verifyWorkoutTemplateExists(request.routineId());
        verifyExercisesExist(request.exerciseIds());

        Workout workout = workoutRepository.save(request.toWorkout(loginUserId));
        request.toHeartRate(workout).ifPresent(workoutHeartRateRepository::save);
        feedRepository.save(request.toFeed(workout));

        return workout.getId();
    }

    public void updateWorkout(UUID loginUserId, UUID workoutId, UpdateWorkoutRequest request) {
        Workout workout = workoutRepository.findByIdAndDeletedAtIsNull(workoutId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.WORKOUT_NOT_FOUND));
        workout.verifyOwner(loginUserId);
        verifyWorkoutTemplateExists(request.routineId());
        verifyExercisesExist(request.exerciseIds());

        workout.replaceWith(request.toWorkout(loginUserId, workout.getClientId()));
    }

    public void deleteWorkout(UUID loginUserId, UUID workoutId) {
        Workout workout = workoutRepository.findByIdAndDeletedAtIsNull(workoutId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.WORKOUT_NOT_FOUND));
        workout.verifyOwner(loginUserId);

        workout.delete();
        workoutHeartRateRepository.deleteByWorkoutId(workoutId);
        feedRepository.findByWorkoutId(workoutId).ifPresent(feedDeleter::delete);
    }

    private void verifyExercisesExist(Set<UUID> exerciseIds) {
        if (exerciseRepository.countByIdIn(exerciseIds) != exerciseIds.size()) {
            throw new FitsetClientErrorException(ClientErrorCode.EXERCISE_NOT_FOUND);
        }
    }

    private void verifyWorkoutTemplateExists(UUID workoutTemplateId) {
        if (workoutTemplateId != null && !workoutTemplateRepository.existsByIdAndDeletedAtIsNull(workoutTemplateId)) {
            throw new FitsetClientErrorException(ClientErrorCode.ROUTINE_NOT_FOUND);
        }
    }
}
