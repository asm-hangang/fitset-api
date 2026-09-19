package com.fitset.fixture.exercise;

import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.entity.MuscleEntity;
import java.util.List;
import java.util.UUID;

public final class MuscleFixture {

    private static final String CHEST_DESCRIPTION = "가슴 앞면을 덮는 대흉근.";
    private static final String BACK_DESCRIPTION = "등 전체를 아우르는 근육.";
    private static final String TRICEPS_DESCRIPTION = "팔 뒤쪽 근육.";

    private MuscleFixture() {}

    public static Muscle chest() {
        return chest(UUID.randomUUID());
    }

    public static Muscle chest(UUID id) {
        return new Muscle(id, "가슴", CHEST_DESCRIPTION, ExerciseFixture.url("muscles/chest.webp"));
    }

    public static Muscle back() {
        return new Muscle(UUID.randomUUID(), "등", BACK_DESCRIPTION, ExerciseFixture.url("muscles/back.webp"));
    }

    public static MuscleEntity chestEntity() {
        return new MuscleEntity("muscles/chest.webp", "가슴", CHEST_DESCRIPTION);
    }

    public static MuscleEntity tricepsEntity() {
        return new MuscleEntity("muscles/triceps.webp", "삼두", TRICEPS_DESCRIPTION);
    }

    public static List<MuscleEntity> defaultEntities() {
        return List.of(chestEntity(), new MuscleEntity("muscles/back.webp", "등", BACK_DESCRIPTION));
    }
}
