package com.fitset.fixture.exercise;

import com.fitset.exercise.domain.Muscle;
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

    public static Muscle chestEntity(UUID id) {
        return withId(chestEntity(), id);
    }

    public static Muscle tricepsEntity(UUID id) {
        return withId(tricepsEntity(), id);
    }

    /** 엔티티 식별자는 영속화 시점에 생기므로, DB 없이 도는 테스트에서는 심어 준다. */
    private static Muscle withId(Muscle entity, UUID id) {
        ReflectionTestUtils.setField(entity, "id", id);

        return entity;
    }

    public static Muscle chestEntity() {
        return new Muscle("muscles/chest.webp", "가슴", CHEST_DESCRIPTION, CHEST_HALF_LIFE_HOURS);
    }

    public static Muscle tricepsEntity() {
        return new Muscle("muscles/triceps.webp", "삼두", TRICEPS_DESCRIPTION, TRICEPS_HALF_LIFE_HOURS);
    }

    public static List<Muscle> defaultEntities() {
        return List.of(chestEntity(),
                new Muscle("muscles/back.webp", "등", BACK_DESCRIPTION, BACK_HALF_LIFE_HOURS));
    }
}
