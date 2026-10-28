package com.fitset.core.domain.fixture.exercise;

import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.ExerciseMuscle;
import com.fitset.core.domain.exercise.MuscleRole;
import com.fitset.core.domain.exercise.equipment.EquipmentCategory;
import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.UUID;

public final class ExercisePersister {

    private ExercisePersister() {}

    public static List<EquipmentCategory> persistDefaults(EntityManager em) {
        List<EquipmentCategory> entities = EquipmentCategoryFixture.defaultEntities();
        entities.forEach(em::persist);
        em.flush();

        return entities;
    }

    public static List<MuscleCategory> persistDefaultMuscles(EntityManager em) {
        List<MuscleCategory> entities = MuscleCategoryFixture.defaultEntities();
        entities.forEach(em::persist);
        em.flush();

        return entities;
    }

    public static Exercise persistBenchPress(EntityManager em) {
        EquipmentCategory barbell = EquipmentCategoryFixture.barbellEntity();
        MuscleCategory chest = MuscleCategoryFixture.chestEntity();
        MuscleCategory triceps = MuscleCategoryFixture.tricepsEntity();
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
