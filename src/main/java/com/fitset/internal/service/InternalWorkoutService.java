package com.fitset.internal.service;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.exercise.service.ExerciseQueryService;
import com.fitset.internal.dto.InternalExerciseSetResponse;
import com.fitset.internal.dto.InternalWorkoutResponse;
import com.fitset.internal.dto.InternalWorkoutSessionResponse;
import com.fitset.user.service.UserService;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.domain.WorkoutSet;
import com.fitset.workout.repository.WorkoutRepository.WorkoutCounts;
import com.fitset.workout.service.WorkoutService;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InternalWorkoutService {

    private static final int RECENT_DEFAULT_DAYS = 14;
    private static final int RECENT_MAX_DAYS = 90;
    private static final int SET_DEFAULT_LIMIT = 500;
    private static final int SET_MAX_LIMIT = 2000;
    private static final int SESSION_DEFAULT_LIMIT = 200;
    private static final int SESSION_MAX_LIMIT = 1000;

    private final UserService userService;
    private final WorkoutService workoutService;
    private final ExerciseQueryService exerciseQueryService;

    public List<InternalWorkoutResponse> getRecentWorkouts(UUID userId, Integer days) {
        userService.verifyUserExists(userId);
        int resolvedDays = days == null ? RECENT_DEFAULT_DAYS : days;
        if (resolvedDays < 1 || resolvedDays > RECENT_MAX_DAYS) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        Instant since = Instant.now().minus(resolvedDays, ChronoUnit.DAYS);

        return workoutService.getRecentWorkoutEntities(userId, since).stream()
                .map(InternalWorkoutResponse::from)
                .toList();
    }

    public List<InternalExerciseSetResponse> getExerciseSets(
            UUID userId, String slug, LocalDate from, LocalDate to, Integer limit) {
        userService.verifyUserExists(userId);
        // 기록 0건(빈 목록)과 구분해야 하므로 종목 존재 여부를 먼저 확인한다.
        exerciseQueryService.getExerciseEntityBySlug(slug);
        InternalPeriod period = InternalPeriod.of(from, to, limit, SET_DEFAULT_LIMIT, SET_MAX_LIMIT);

        return workoutService
                .getExerciseSetEntities(userId, slug, period.fromInclusive(), period.toExclusive(), period.limit())
                .stream()
                .sorted(Comparator.comparing((WorkoutSet set) -> set.getWorkoutExercise().getWorkout().getStartedAt())
                        .thenComparingInt(WorkoutSet::getOrderIndex))
                .map(InternalExerciseSetResponse::from)
                .toList();
    }

    public List<InternalWorkoutSessionResponse> getWorkoutSessions(
            UUID userId, LocalDate from, LocalDate to, Integer limit) {
        userService.verifyUserExists(userId);
        InternalPeriod period = InternalPeriod.of(from, to, limit, SESSION_DEFAULT_LIMIT, SESSION_MAX_LIMIT);

        List<Workout> sessions = workoutService.getSessionEntities(
                userId, period.fromInclusive(), period.toExclusive(), period.limit());
        Map<UUID, WorkoutCounts> counts = workoutService.getSessionCounts(
                        sessions.stream().map(Workout::getId).toList()).stream()
                .collect(Collectors.toMap(WorkoutCounts::getWorkoutId, Function.identity()));

        return sessions.stream()
                .sorted(Comparator.comparing(Workout::getStartedAt))
                .map(session -> {
                    WorkoutCounts count = counts.get(session.getId());
                    return InternalWorkoutSessionResponse.of(
                            session,
                            count == null ? 0 : count.getExerciseCount(),
                            count == null ? 0 : count.getSetCount());
                })
                .toList();
    }
}
