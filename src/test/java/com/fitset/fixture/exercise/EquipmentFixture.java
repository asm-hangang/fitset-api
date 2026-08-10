package com.fitset.fixture.exercise;

import com.fitset.exercise.domain.Equipment;
import java.util.List;

public final class EquipmentFixture {

    private EquipmentFixture() {}

    public static Equipment barbell() {
        return Equipment.create("barbell", "바벨");
    }

    public static Equipment dumbbell() {
        return Equipment.create("dumbbell", "덤벨");
    }

    public static List<Equipment> defaults() {
        return List.of(barbell(), dumbbell());
    }
}
