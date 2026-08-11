package com.fitset.workout.service;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.common.support.InternalPeriod;
import com.fitset.exercise.dto.ExerciseSummary;
import com.fitset.exercise.repository.ExerciseRepository;
import com.fitset.user.repository.UserRepository;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.domain.WorkoutSet;
import com.fitset.workout.dto.InternalExerciseSetResponse;
import com.fitset.workout.dto.InternalWorkoutResponse;
import com.fitset.workout.dto.InternalWorkoutSessionResponse;
import com.fitset.workout.repository.WorkoutRepository;
import com.fitset.workout.repository.WorkoutRepository.WorkoutCounts;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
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

    private final WorkoutRepository workoutRepository;
    private final UserRepository userRepository;
    private final ExerciseRepository exerciseRepository;

    public List<InternalWorkoutResponse> getRecentWorkouts(UUID userId, Integer days) {
        verifyUserExists(userId);
        int resolvedDays = days == null ? RECENT_DEFAULT_DAYS : days;
        if (resolvedDays < 1 || resolvedDays > RECENT_MAX_DAYS) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        Instant since = Instant.now().minus(resolvedDays, ChronoUnit.DAYS);

        List<Workout> workouts =
                workoutRepository.findAllByUserIdAndStartedAtGreaterThanEqualOrderByStartedAtDesc(userId, since);
        // 세션마다 조회하면 세션 수만큼 쿼리가 늘어나므로 전체 종목을 한 번에 읽는다.
        Map<UUID, ExerciseSummary> summaries = findExerciseSummaries(
                workouts.stream().map(Workout::exerciseIds).flatMap(List::stream).toList());

        return workouts.stream()
                .map(workout -> InternalWorkoutResponse.from(workout, summaries))
                .toList();
    }

    public List<InternalExerciseSetResponse> getExerciseSets(
            UUID userId, String slug, LocalDate from, LocalDate to, Integer limit) {
        verifyUserExists(userId);
        // 기록 0건(빈 목록)과 구분해야 하므로 종목 존재 여부를 먼저 확인한다.
        UUID exerciseId = exerciseRepository.findIdBySlug(slug)
                .orElseThrow(() -> new BusinessException(ErrorCode.EXERCISE_NOT_FOUND));
        InternalPeriod period = InternalPeriod.of(from, to, limit, SET_DEFAULT_LIMIT, SET_MAX_LIMIT);

        return workoutRepository
                .findSetsByUserIdAndExerciseId(
                        userId, exerciseId, period.fromInclusive(), period.toExclusive(), Limit.of(period.limit()))
                .stream()
                .sorted(Comparator.comparing((WorkoutSet set) -> set.getWorkoutExercise().getWorkout().getStartedAt())
                        .thenComparingInt(WorkoutSet::getOrderIndex))
                .map(InternalExerciseSetResponse::from)
                .toList();
    }

    public List<InternalWorkoutSessionResponse> getWorkoutSessions(
            UUID userId, LocalDate from, LocalDate to, Integer limit) {
        verifyUserExists(userId);
        InternalPeriod period = InternalPeriod.of(from, to, limit, SESSION_DEFAULT_LIMIT, SESSION_MAX_LIMIT);

        List<Workout> sessions =
                workoutRepository.findAllByUserIdAndStartedAtGreaterThanEqualAndStartedAtLessThanOrderByStartedAtDesc(
                        userId, period.fromInclusive(), period.toExclusive(), Limit.of(period.limit()));
        Map<UUID, WorkoutCounts> counts = countsByWorkoutId(sessions);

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

    // 세션이 없으면 빈 IN 절로 집계 쿼리를 날리게 되므로 먼저 끊는다.
    private Map<UUID, WorkoutCounts> countsByWorkoutId(List<Workout> sessions) {
        if (sessions.isEmpty()) {
            return Map.of();
        }
        return workoutRepository
                .countExercisesAndSetsByWorkoutIds(
                        sessions.stream().map(Workout::getId).toList())
                .stream()
                .collect(Collectors.toMap(WorkoutCounts::getWorkoutId, Function.identity()));
    }

    private void verifyUserExists(UUID userId) {
        if (!userRepository.existsById(userId)) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }
    }

    /** ID 하나라도 없으면 실패시켜, 존재 확인과 값 조회를 한 번에 끝낸다. */
    private Map<UUID, ExerciseSummary> findExerciseSummaries(Collection<UUID> exerciseIds) {
        Set<UUID> distinctIds = Set.copyOf(exerciseIds);
        if (distinctIds.isEmpty()) {
            return Map.of();
        }
        Map<UUID, ExerciseSummary> summaries = exerciseRepository.findSummariesByIds(distinctIds).stream()
                .collect(Collectors.toMap(ExerciseSummary::id, Function.identity()));
        if (summaries.size() != distinctIds.size()) {
            throw new BusinessException(ErrorCode.EXERCISE_NOT_FOUND);
        }
        return summaries;
    }
}
