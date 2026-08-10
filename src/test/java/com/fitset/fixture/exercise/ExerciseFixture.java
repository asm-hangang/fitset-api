package com.fitset.fixture.exercise;

import com.fitset.exercise.domain.Difficulty;
import com.fitset.exercise.domain.Equipment;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseType;
import com.fitset.exercise.domain.Instruction;
import java.util.List;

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

    /** 세트 필수값 규칙이 종목 타입마다 다르므로, 타입만 바꿔 끼울 수 있는 종목을 만든다. */
    public static Exercise exerciseOf(ExerciseType type) {
        return Exercise.create(
                "종목",
                "slug-" + type,
                Difficulty.BEGINNER,
                type,
                EquipmentFixture.barbell(),
                List.of(new Instruction(1, "설명")));
    }
}
