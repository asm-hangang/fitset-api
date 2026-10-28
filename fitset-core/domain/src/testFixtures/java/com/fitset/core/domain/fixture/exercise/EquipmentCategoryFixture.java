package com.fitset.core.domain.fixture.exercise;

import com.fitset.core.domain.exercise.equipment.EquipmentCategory;
import java.util.List;
import java.util.UUID;
import org.springframework.test.util.ReflectionTestUtils;

public final class EquipmentCategoryFixture {

    public static final String BARBELL_NAME = "바벨";
    public static final String BARBELL_THUMBNAIL_KEY = "equipments/barbell.webp";
    public static final String BARBELL_THUMBNAIL_URL = ExerciseFixture.url(BARBELL_THUMBNAIL_KEY);

    private static final String BARBELL_DESCRIPTION = "긴 봉 양 끝에 원판을 끼워 쓰는 기구.";
    private static final String DUMBBELL_DESCRIPTION = "한 손으로 드는 짧은 기구.";

    private EquipmentCategoryFixture() {}

    public static EquipmentCategory barbellEntity() {
        return new EquipmentCategory(BARBELL_THUMBNAIL_KEY, BARBELL_NAME, BARBELL_DESCRIPTION);
    }

    public static EquipmentCategory barbellEntity(UUID id) {
        EquipmentCategory entity = barbellEntity();
        ReflectionTestUtils.setField(entity, "id", id);

        return entity;
    }

    public static List<EquipmentCategory> defaultEntities() {
        return List.of(barbellEntity(),
                new EquipmentCategory("equipments/dumbbell.webp", "덤벨", DUMBBELL_DESCRIPTION));
    }
}
