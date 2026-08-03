package com.fitset.fixture.exercise;

import com.fitset.exercise.domain.Difficulty;
import com.fitset.exercise.domain.Equipment;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseMuscle;
import com.fitset.exercise.domain.ExerciseType;
import com.fitset.exercise.domain.Instruction;
import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.domain.MuscleRole;
import jakarta.persistence.EntityManager;
import java.util.List;

public final class ExerciseFixture {

    private ExerciseFixture() {}

    public static Exercise persistBenchPress(EntityManager em) {
        Equipment barbell = Equipment.create("barbell", "바벨");
        Muscle chest = Muscle.create("chest", "가슴");
        Muscle triceps = Muscle.create("triceps", "삼두");
        em.persist(barbell);
        em.persist(chest);
        em.persist(triceps);

        Exercise exercise = Exercise.create(
                "바벨 벤치프레스",
                "barbell-bench-press",
                Difficulty.INTERMEDIATE,
                ExerciseType.WEIGHT_AND_REPS,
                barbell,
                List.of(
                        new Instruction(1, "벤치에 누워 바를 어깨너비보다 약간 넓게 잡는다."),
                        new Instruction(2, "바를 가슴 중앙까지 내렸다가 밀어 올린다.")));
        em.persist(exercise);

        em.persist(ExerciseMuscle.create(exercise, chest, MuscleRole.PRIMARY));
        em.persist(ExerciseMuscle.create(exercise, triceps, MuscleRole.SECONDARY));

        em.flush();
        em.clear();
        return exercise;
    }
}
