package com.fitset.fixture.exercise;

import com.fitset.exercise.domain.MuscleRole;
import com.fitset.exercise.domain.Equipment;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseMuscle;
import com.fitset.exercise.domain.Muscle;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.UUID;

public final class ExercisePersister {

    private ExercisePersister() {}

    public static List<Equipment> persistDefaults(EntityManager em) {
        List<Equipment> entities = EquipmentFixture.defaultEntities();
        entities.forEach(em::persist);
        em.flush();

        return entities;
    }

    public static List<Muscle> persistDefaultMuscles(EntityManager em) {
        List<Muscle> entities = MuscleFixture.defaultEntities();
        entities.forEach(em::persist);
        em.flush();

        return entities;
    }

    public static Exercise persistBenchPress(EntityManager em) {
        Equipment barbell = EquipmentFixture.barbellEntity();
        Muscle chest = MuscleFixture.chestEntity();
        Muscle triceps = MuscleFixture.tricepsEntity();
        em.persist(barbell);
        em.persist(chest);
        em.persist(triceps);
        em.flush();

        Exercise entity = ExerciseFixture.benchPressEntity(barbell.getId());
        em.persist(entity);
        em.persist(new ExerciseMuscle(entity.getId(), chest.getId(), MuscleRole.PRIMARY));
        em.persist(new ExerciseMuscle(entity.getId(), triceps.getId(), MuscleRole.SECONDARY));
        em.flush();
        em.clear();

        return em.find(Exercise.class, entity.getId());
    }

    /** thumbnailKey 가 유일해야 해서 벤치프레스를 한 번 더 심을 수 없다. 두 번째 종목이 필요한 자리가 쓴다. */
    public static Exercise persistSquat(EntityManager em, UUID equipmentId) {
        return persist(em, ExerciseFixture.squatEntity(equipmentId));
    }

    public static Exercise persistPullUp(EntityManager em, UUID equipmentId) {
        return persist(em, ExerciseFixture.pullUpEntity(equipmentId));
    }

    public static Exercise persistPlank(EntityManager em, UUID equipmentId) {
        return persist(em, ExerciseFixture.plankEntity(equipmentId));
    }

    private static Exercise persist(EntityManager em, Exercise entity) {
        em.persist(entity);
        em.flush();

        return entity;
    }
}
