package com.fitset.exercise.domain.fixture;

import com.fitset.exercise.domain.Muscle;
import jakarta.persistence.EntityManager;
import java.util.List;

public final class MuscleFixture {

    private MuscleFixture() {}

    public static List<Muscle> persistDefaults(EntityManager em) {
        List<Muscle> muscles = List.of(Muscle.create("chest", "가슴"), Muscle.create("back", "등"));
        muscles.forEach(em::persist);
        em.flush();
        return muscles;
    }
}
