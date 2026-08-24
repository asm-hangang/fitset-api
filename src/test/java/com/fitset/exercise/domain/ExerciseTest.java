package com.fitset.exercise.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ExerciseTest {

    private static final UUID EQUIPMENT_ID = UUID.randomUUID();

    private static List<Instruction> instructions() {
        return List.of(new Instruction(1, "준비"), new Instruction(2, "수행"));
    }

    @Nested
    class 사용자는_종목을_생성할_수_있다 {


        @Test
        void 장비가_없으면_생성할_수_없다() {
            assertThatThrownBy(() -> Exercise.create(
                "벤치프레스",
                "thumbnails/bench-press.webp",
                "videos/bench-press.mp4",
                            Difficulty.INTERMEDIATE,
                            ExerciseType.WEIGHT_AND_REPS,
                            null,
                            instructions()))
                    .isInstanceOf(NullPointerException.class);
        }

        @Test
        void 기록_방식이_없으면_생성할_수_없다() {
            assertThatThrownBy(() -> Exercise.create(
                "벤치프레스",
                "thumbnails/bench-press.webp",
                "videos/bench-press.mp4", Difficulty.INTERMEDIATE, null, EQUIPMENT_ID, instructions()))
                    .isInstanceOf(NullPointerException.class);
        }

        @Test
        void 유효한_값이면_생성된다() {
            Exercise exercise = Exercise.create(
                "벤치프레스",
                "thumbnails/bench-press.webp",
                "videos/bench-press.mp4",
                    Difficulty.INTERMEDIATE,
                    ExerciseType.WEIGHT_AND_REPS,
                    EQUIPMENT_ID,
                    instructions());

            assertThat(exercise.getName()).isEqualTo("벤치프레스");
            assertThat(exercise.getDifficulty()).isEqualTo(Difficulty.INTERMEDIATE);
            assertThat(exercise.getExerciseType()).isEqualTo(ExerciseType.WEIGHT_AND_REPS);
            assertThat(exercise.getEquipmentId()).isEqualTo(EQUIPMENT_ID);
            assertThat(exercise.getInstructions()).hasSize(2);
        }
    }

    @Nested
    class 사용자는_유사한_종목을_추천받을_수_있다 {

        @Test
        void 썸네일_키에서_디렉토리와_확장자를_뗀_동작_토큰을_얻는다() {
            Exercise exercise = Exercise.create(
                    "아놀드 프레스",
                    "thumbnails/dumbbell-arnold-press.webp",
                    "videos/dumbbell-arnold-press.mp4",
                    Difficulty.INTERMEDIATE,
                    ExerciseType.WEIGHT_AND_REPS,
                    EQUIPMENT_ID,
                    instructions());

            assertThat(exercise.movementToken()).isEqualTo("dumbbell-arnold-press");
        }
    }
}
