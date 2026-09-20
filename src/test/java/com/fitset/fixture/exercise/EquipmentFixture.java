package com.fitset.fixture.exercise;

import com.fitset.exercise.entity.EquipmentEntity;
import java.util.List;
import java.util.UUID;

public final class EquipmentFixture {

    public static final String BARBELL_NAME = "바벨";
    public static final String BARBELL_THUMBNAIL_KEY = "equipments/barbell.webp";
    public static final String BARBELL_THUMBNAIL_URL = ExerciseFixture.url(BARBELL_THUMBNAIL_KEY);

    private static final String BARBELL_DESCRIPTION = "긴 봉 양 끝에 원판을 끼워 쓰는 기구.";
    private static final String DUMBBELL_DESCRIPTION = "한 손으로 드는 짧은 기구.";

    private EquipmentFixture() {}

    public static EquipmentEntity barbellEntity() {
        return new EquipmentEntity(BARBELL_THUMBNAIL_KEY, BARBELL_NAME, BARBELL_DESCRIPTION);
    }

    public static List<EquipmentEntity> defaultEntities() {
        return List.of(barbellEntity(),
                new EquipmentEntity("equipments/dumbbell.webp", "덤벨", DUMBBELL_DESCRIPTION));
    }
}
