package com.fitset.fixture.routine;

import com.fitset.exercise.domain.Exercise;
import com.fitset.routine.domain.Routine;
import com.fitset.routine.domain.RoutineExercise;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.UUID;

public final class RoutineFixture {

    private RoutineFixture() {}

    /** 종목 1개(2세트)로 구성된 루틴을 지정 소유자로 영속화하고 clear 후 반환한다. */
    public static Routine persistChestRoutine(EntityManager em, UUID userId, Exercise exercise) {
        Exercise managed = em.find(Exercise.class, exercise.getId());

        Routine routine = Routine.create(userId, "가슴·삼두 루틴 A");
        RoutineExercise routineExercise = routine.addExercise(managed, 0);
        routineExercise.addSet(0, new BigDecimal("60.00"), 10, null);
        routineExercise.addSet(1, new BigDecimal("60.00"), 10, null);
        em.persist(routine);

        em.flush();
        em.clear();
        return routine;
    }
}
