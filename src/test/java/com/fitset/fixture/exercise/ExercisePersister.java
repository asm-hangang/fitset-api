package com.fitset.fixture.exercise;

import com.fitset.exercise.domain.Equipment;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseMuscle;
import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.domain.MuscleRole;
import jakarta.persistence.EntityManager;
import java.util.List;

/**
 * 운동 라이브러리(장비·근육·종목) 영속화 전담. 픽스처가 만든 객체를 저장한다.
 *
 * <p>종목-근육 조인은 {@code ExerciseMuscle} 이 단방향 소유 측이라 cascade 가 타지 않아 따로 저장한다.
 */
public final class ExercisePersister {

    private ExercisePersister() {}

    public static List<Equipment> persistDefaults(EntityManager em) {
        List<Equipment> equipments = EquipmentFixture.defaults();
        equipments.forEach(em::persist);
        em.flush();
        return equipments;
    }

    public static List<Muscle> persistDefaultMuscles(EntityManager em) {
        List<Muscle> muscles = MuscleFixture.defaults();
        muscles.forEach(em::persist);
        em.flush();
        return muscles;
    }

    public static Exercise persistBenchPress(EntityManager em) {
        Equipment barbell = EquipmentFixture.barbell();
        Muscle chest = MuscleFixture.chest();
        Muscle triceps = MuscleFixture.triceps();
        em.persist(barbell);
        em.persist(chest);
        em.persist(triceps);

        Exercise exercise = ExerciseFixture.benchPress(barbell);
        em.persist(exercise);
        em.persist(ExerciseMuscle.create(exercise, chest, MuscleRole.PRIMARY));
        em.persist(ExerciseMuscle.create(exercise, triceps, MuscleRole.SECONDARY));

        em.flush();
        em.clear();
        return exercise;
    }
}
