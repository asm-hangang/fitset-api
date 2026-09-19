package com.fitset.fixture.exercise;

import com.fitset.exercise.domain.Equipment;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseMuscle;
import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.domain.MuscleRole;
import com.fitset.exercise.entity.EquipmentEntity;
import com.fitset.exercise.entity.ExerciseEntity;
import com.fitset.exercise.entity.ExerciseMuscleEntity;
import com.fitset.exercise.entity.MuscleEntity;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.UUID;

/** 종목-근육 조인은 별도 테이블이라 종목과 함께 따로 심는다. 리더가 하는 조립을 픽스처가 그대로 따라 한다. */
public final class ExercisePersister {

    private ExercisePersister() {}

    public static List<Equipment> persistDefaults(EntityManager em) {
        List<EquipmentEntity> entities = EquipmentFixture.defaultEntities();
        entities.forEach(em::persist);
        em.flush();
        return entities.stream()
                .map(entity -> new Equipment(entity.getId(), entity.getName(), entity.getDescription(),
                        ExerciseFixture.url(entity.getThumbnailKey())))
                .toList();
    }

    public static List<Muscle> persistDefaultMuscles(EntityManager em) {
        List<MuscleEntity> entities = MuscleFixture.defaultEntities();
        entities.forEach(em::persist);
        em.flush();
        return entities.stream()
                .map(entity -> new Muscle(entity.getId(), entity.getName(), entity.getDescription(),
                        ExerciseFixture.url(entity.getThumbnailKey())))
                .toList();
    }

    public static Exercise persistBenchPress(EntityManager em) {
        EquipmentEntity barbell = EquipmentFixture.barbellEntity();
        MuscleEntity chest = MuscleFixture.chestEntity();
        MuscleEntity triceps = MuscleFixture.tricepsEntity();
        em.persist(barbell);
        em.persist(chest);
        em.persist(triceps);
        em.flush();

        ExerciseEntity entity = ExerciseFixture.benchPressEntity(barbell.getId());
        em.persist(entity);
        List<ExerciseMuscle> muscles = List.of(
                persistMuscle(em, entity.getId(), chest.getId(), MuscleRole.PRIMARY),
                persistMuscle(em, entity.getId(), triceps.getId(), MuscleRole.SECONDARY));

        em.flush();
        em.clear();
        return ExerciseFixture.benchPress(entity.getId(), barbell.getId(), muscles);
    }

    /** thumbnailKey 가 유일해야 해서 벤치프레스를 한 번 더 심을 수 없다. 두 번째 종목이 필요한 자리가 쓴다. */
    public static Exercise persistSquat(EntityManager em, UUID equipmentId) {
        return persist(em, ExerciseFixture.squatEntity(equipmentId), equipmentId);
    }

    /** 횟수만 남기는 맨몸 종목. */
    public static Exercise persistPullUp(EntityManager em, UUID equipmentId) {
        return persist(em, ExerciseFixture.pullUpEntity(equipmentId), equipmentId);
    }

    /** 버틴 시간만 남기는 종목. */
    public static Exercise persistPlank(EntityManager em, UUID equipmentId) {
        return persist(em, ExerciseFixture.plankEntity(equipmentId), equipmentId);
    }

    private static Exercise persist(EntityManager em, ExerciseEntity entity, UUID equipmentId) {
        em.persist(entity);
        em.flush();
        return new Exercise(entity.getId(), entity.getName(),
                ExerciseFixture.url(entity.getThumbnailKey()), ExerciseFixture.url(entity.getVideoKey()),
                entity.getDifficulty(), entity.getExerciseType(), equipmentId, entity.getInstructions(), List.of());
    }

    private static ExerciseMuscle persistMuscle(EntityManager em, UUID exerciseId, UUID muscleId, MuscleRole role) {
        ExerciseMuscleEntity entity = new ExerciseMuscleEntity(exerciseId, muscleId, role);
        em.persist(entity);
        return new ExerciseMuscle(entity.getId(), muscleId, role);
    }
}
