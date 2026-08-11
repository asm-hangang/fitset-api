package com.fitset.fixture.exercise;

import com.fitset.exercise.domain.Difficulty;
import com.fitset.exercise.domain.Equipment;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseType;
import com.fitset.exercise.domain.Instruction;
import com.fitset.exercise.dto.ExerciseSummary;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

public final class ExerciseFixture {

    private ExerciseFixture() {}

    public static Exercise benchPress() {
        return benchPress(EquipmentFixture.barbell());
    }

    public static Exercise benchPress(Equipment equipment) {
        return Exercise.create(
                "바벨 벤치프레스",
                "barbell-bench-press",
                Difficulty.INTERMEDIATE,
                ExerciseType.WEIGHT_AND_REPS,
                equipment,
                List.of(
                        new Instruction(1, "벤치에 누워 바를 어깨너비보다 약간 넓게 잡는다."),
                        new Instruction(2, "바를 가슴 중앙까지 내렸다가 밀어 올린다.")));
    }

    /** 호출부가 만든 종목 ID 를 미리 알 수 없어 인자로 받아 키를 맞춘다. */
    public static Map<UUID, ExerciseSummary> summariesOf(Collection<UUID> exerciseIds) {
        return exerciseIds.stream()
                .distinct()
                .collect(Collectors.toMap(
                        id -> id,
                        id -> new ExerciseSummary(
                                id, "barbell-bench-press", "바벨 벤치프레스", ExerciseType.WEIGHT_AND_REPS)));
    }

    /** countByIdIn 스텁용 — 요청한 ID 가 모두 실재하는 상황. */
    public static long allExist(Collection<UUID> exerciseIds) {
        return exerciseIds.size();
    }

    public static List<ExerciseSummary> summaryListOf(Collection<UUID> exerciseIds) {
        return List.copyOf(summariesOf(exerciseIds).values());
    }
}
