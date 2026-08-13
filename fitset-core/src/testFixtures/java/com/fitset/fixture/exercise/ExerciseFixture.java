package com.fitset.fixture.exercise;

import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;

import com.fitset.exercise.Difficulty;
import com.fitset.exercise.Exercise;
import com.fitset.exercise.ExerciseType;
import com.fitset.exercise.Instruction;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class ExerciseFixture {

    private ExerciseFixture() {}

    public static Exercise benchPress() {
        return benchPress(UUID.randomUUID());
    }

    public static Exercise benchPress(UUID equipmentId) {
        return Exercise.create(
                "바벨 벤치프레스",
                "barbell-bench-press",
                Difficulty.INTERMEDIATE,
                ExerciseType.WEIGHT_AND_REPS,
                equipmentId,
                List.of(
                        new Instruction(1, "벤치에 누워 바를 어깨너비보다 약간 넓게 잡는다."),
                        new Instruction(2, "바를 가슴 중앙까지 내렸다가 밀어 올린다.")));
    }

    /** countByIdIn 스텁용 — 요청한 ID 가 모두 실재하는 상황. */
    public static long allExist(Collection<UUID> exerciseIds) {
        return exerciseIds.size();
    }

    /** 호출부가 만든 종목 ID 를 미리 알 수 없어 인자로 받아 키를 맞춘다. 영속 전 엔티티는 id 가 null 이라 목으로 대신한다. */
    public static List<Exercise> exercisesOf(Collection<UUID> exerciseIds) {
        return exerciseIds.stream().distinct().map(ExerciseFixture::benchPressWithId).toList();
    }

    /** ExerciseReader.readAllByIds 스텁용 — 요청한 ID 로 채운 맵. */
    public static Map<UUID, Exercise> exerciseMapOf(Collection<UUID> exerciseIds) {
        return exercisesOf(exerciseIds).stream()
                .collect(Collectors.toMap(Exercise::getId, Function.identity()));
    }

    private static Exercise benchPressWithId(UUID id) {
        Exercise exercise = mock(Exercise.class);
        lenient().when(exercise.getId()).thenReturn(id);
        lenient().when(exercise.getSlug()).thenReturn("barbell-bench-press");
        lenient().when(exercise.getName()).thenReturn("바벨 벤치프레스");
        lenient().when(exercise.getExerciseType()).thenReturn(ExerciseType.WEIGHT_AND_REPS);
        return exercise;
    }
}
