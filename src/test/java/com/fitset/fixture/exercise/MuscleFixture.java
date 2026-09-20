package com.fitset.fixture.exercise;

import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.entity.MuscleEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.test.util.ReflectionTestUtils;

public final class MuscleFixture {

    public static final int CHEST_HALF_LIFE_HOURS = 48;
    public static final int BACK_HALF_LIFE_HOURS = 48;
    public static final int TRICEPS_HALF_LIFE_HOURS = 24;

    private static final String CHEST_DESCRIPTION = "가슴 앞면을 덮는 대흉근.";
    private static final String BACK_DESCRIPTION = "등 전체를 아우르는 근육.";
    private static final String TRICEPS_DESCRIPTION = "팔 뒤쪽 근육.";

    private MuscleFixture() {}

    public static Muscle chest() {
        return chest(UUID.randomUUID());
    }

    public static Muscle chest(UUID id) {
        return new Muscle(id, "가슴", CHEST_DESCRIPTION, ExerciseFixture.url("muscles/chest.webp"),
                CHEST_HALF_LIFE_HOURS);
    }

    public static Muscle back() {
        return new Muscle(UUID.randomUUID(), "등", BACK_DESCRIPTION, ExerciseFixture.url("muscles/back.webp"),
                BACK_HALF_LIFE_HOURS);
    }

    public static Muscle triceps(UUID id) {
        return new Muscle(id, "삼두", TRICEPS_DESCRIPTION, ExerciseFixture.url("muscles/triceps.webp"),
                TRICEPS_HALF_LIFE_HOURS);
    }

    public static MuscleEntity chestEntity(UUID id) {
        return withId(chestEntity(), id);
    }

    public static MuscleEntity tricepsEntity(UUID id) {
        return withId(tricepsEntity(), id);
    }

    /** 엔티티 식별자는 영속화 시점에 생기므로, DB 없이 도는 테스트에서는 심어 준다. */
    private static MuscleEntity withId(MuscleEntity entity, UUID id) {
        ReflectionTestUtils.setField(entity, "id", id);

        return entity;
    }

    public static MuscleEntity chestEntity() {
        return new MuscleEntity("muscles/chest.webp", "가슴", CHEST_DESCRIPTION, CHEST_HALF_LIFE_HOURS);
    }

    public static MuscleEntity tricepsEntity() {
        return new MuscleEntity("muscles/triceps.webp", "삼두", TRICEPS_DESCRIPTION, TRICEPS_HALF_LIFE_HOURS);
    }

    public static List<MuscleEntity> defaultEntities() {
        return List.of(chestEntity(),
                new MuscleEntity("muscles/back.webp", "등", BACK_DESCRIPTION, BACK_HALF_LIFE_HOURS));
    }
}
