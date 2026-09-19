package com.fitset.workout.domain;

import static java.util.Objects.requireNonNull;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

// 종목·세트의 순번은 따로 두지 않는다. 담긴 순서가 곧 순번이다.
public record Workout(
        UUID id,
        UUID userId,
        UUID workoutTemplateId,
        Instant startedAt,
        Instant endedAt,
        int activeDuration,
        List<WorkoutExercise> exercises
) {

    public Workout {
        requireNonNull(userId);
        validateSession(startedAt, endedAt, activeDuration);
        exercises = List.copyOf(exercises);
    }

    // 세션 수정은 부분 변경이 아니라 통째 교체다. 커밋한 기록을 조각내 고치지 않는다.
    public Workout replaceWith(Workout other) {
        return new Workout(id, userId, other.workoutTemplateId, other.startedAt, other.endedAt,
                other.activeDuration, other.exercises);
    }

    private static void validateSession(Instant startedAt, Instant endedAt, int activeDuration) {
        if (requireNonNull(endedAt).isBefore(requireNonNull(startedAt))) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        if (activeDuration > elapsedSeconds(startedAt, endedAt)) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
    }

    // 일시정지 시간은 저장하지 않고 유도한다. 함께 저장하면 경과 시간과 어긋난 값이 남을 수 있다.
    public int pause() {
        return elapsedSeconds(startedAt, endedAt) - activeDuration;
    }

    private static int elapsedSeconds(Instant startedAt, Instant endedAt) {
        return (int) Duration.between(startedAt, endedAt).toSeconds();
    }

    public int exerciseCount() {
        return exercises.size();
    }

    public List<UUID> exerciseIds() {
        return exercises.stream().map(WorkoutExercise::exerciseId).distinct().toList();
    }

    public void verifyOwner(UUID userId) {
        if (!this.userId.equals(userId)) {
            throw new BusinessException(ErrorCode.WORKOUT_FORBIDDEN);
        }
    }
}
