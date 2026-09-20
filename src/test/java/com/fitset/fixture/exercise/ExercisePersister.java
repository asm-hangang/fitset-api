package com.fitset.fixture.exercise;

import com.fitset.exercise.domain.MuscleRole;
import com.fitset.exercise.entity.EquipmentEntity;
import com.fitset.exercise.entity.ExerciseEntity;
import com.fitset.exercise.entity.ExerciseMuscleEntity;
import com.fitset.exercise.entity.MuscleEntity;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.UUID;

public final class ExercisePersister {

    private ExercisePersister() {}

    public static List<EquipmentEntity> persistDefaults(EntityManager em) {
        List<EquipmentEntity> entities = EquipmentFixture.defaultEntities();
        entities.forEach(em::persist);
        em.flush();

        return entities;
    }

    public static List<MuscleEntity> persistDefaultMuscles(EntityManager em) {
        List<MuscleEntity> entities = MuscleFixture.defaultEntities();
        entities.forEach(em::persist);
        em.flush();

        return entities;
    }

    public static ExerciseEntity persistBenchPress(EntityManager em) {
        EquipmentEntity barbell = EquipmentFixture.barbellEntity();
        MuscleEntity chest = MuscleFixture.chestEntity();
        MuscleEntity triceps = MuscleFixture.tricepsEntity();
        em.persist(barbell);
        em.persist(chest);
        em.persist(triceps);
        em.flush();

        ExerciseEntity entity = ExerciseFixture.benchPressEntity(barbell.getId());
        em.persist(entity);
        em.persist(new ExerciseMuscleEntity(entity.getId(), chest.getId(), MuscleRole.PRIMARY));
        em.persist(new ExerciseMuscleEntity(entity.getId(), triceps.getId(), MuscleRole.SECONDARY));
        em.flush();
        em.clear();

        return em.find(ExerciseEntity.class, entity.getId());
    }

    /** thumbnailKey 가 유일해야 해서 벤치프레스를 한 번 더 심을 수 없다. 두 번째 종목이 필요한 자리가 쓴다. */
    public static ExerciseEntity persistSquat(EntityManager em, UUID equipmentId) {
        return persist(em, ExerciseFixture.squatEntity(equipmentId));
    }

    public static ExerciseEntity persistPullUp(EntityManager em, UUID equipmentId) {
        return persist(em, ExerciseFixture.pullUpEntity(equipmentId));
    }

    public static ExerciseEntity persistPlank(EntityManager em, UUID equipmentId) {
        return persist(em, ExerciseFixture.plankEntity(equipmentId));
    }

    private static ExerciseEntity persist(EntityManager em, ExerciseEntity entity) {
        em.persist(entity);
        em.flush();

        return entity;
    }
}
