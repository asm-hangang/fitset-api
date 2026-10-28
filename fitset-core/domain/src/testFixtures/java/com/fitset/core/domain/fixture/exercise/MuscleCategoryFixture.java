package com.fitset.core.domain.fixture.exercise;

import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import java.util.List;
import java.util.UUID;
import org.springframework.test.util.ReflectionTestUtils;

public final class MuscleCategoryFixture {

    public static final int CHEST_HALF_LIFE_HOURS = 48;
    public static final int BACK_HALF_LIFE_HOURS = 48;
    public static final int TRICEPS_HALF_LIFE_HOURS = 24;

    private static final String CHEST_DESCRIPTION = "가슴 앞면을 덮는 대흉근.";
    private static final String BACK_DESCRIPTION = "등 전체를 아우르는 근육.";
    private static final String TRICEPS_DESCRIPTION = "팔 뒤쪽 근육.";
    private static final String SHOULDER_DESCRIPTION = "어깨를 덮는 삼각근.";

    private MuscleCategoryFixture() {}

    public static MuscleCategory chestEntity(UUID id) {
        return withId(chestEntity(), id);
    }

    public static MuscleCategory tricepsEntity(UUID id) {
        return withId(tricepsEntity(), id);
    }

    public static MuscleCategory shoulderEntity(UUID id) {
        return withId(
                new MuscleCategory("muscles/shoulder.webp", "어깨", SHOULDER_DESCRIPTION, TRICEPS_HALF_LIFE_HOURS), id);
    }

    private static MuscleCategory withId(MuscleCategory entity, UUID id) {
        ReflectionTestUtils.setField(entity, "id", id);

        return entity;
    }

    public static MuscleCategory chestEntity() {
        return new MuscleCategory("muscles/chest.webp", "가슴", CHEST_DESCRIPTION, CHEST_HALF_LIFE_HOURS);
    }

    public static MuscleCategory tricepsEntity() {
        return new MuscleCategory("muscles/triceps.webp", "삼두", TRICEPS_DESCRIPTION, TRICEPS_HALF_LIFE_HOURS);
    }

    public static MuscleCategory backEntity() {
        return new MuscleCategory("muscles/back.webp", "등", BACK_DESCRIPTION, BACK_HALF_LIFE_HOURS);
    }

    public static List<MuscleCategory> defaultEntities() {
        return List.of(chestEntity(), backEntity());
    }
}
