package com.fitset.fixture.exercise;

import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;

import com.fitset.exercise.equipment.domain.Equipment;
import java.util.List;
import java.util.UUID;

public final class EquipmentFixture {

    private EquipmentFixture() {}

    public static Equipment barbell() {
        return Equipment.create("equipments/barbell.webp", "바벨", "긴 봉 양 끝에 원판을 끼워 쓰는 기구.");
    }

    public static Equipment dumbbell() {
        return Equipment.create("equipments/dumbbell.webp", "덤벨", "한 손으로 드는 짧은 기구.");
    }

    /** 영속 전 엔티티는 id 가 null 이라, id 로 조회한 장비가 필요한 자리에는 목으로 대신한다. */
    public static Equipment barbellWithId(UUID id) {
        Equipment equipment = mock(Equipment.class);
        lenient().when(equipment.getId()).thenReturn(id);
        lenient().when(equipment.getThumbnailKey()).thenReturn("equipments/barbell.webp");
        lenient().when(equipment.getName()).thenReturn("바벨");
        return equipment;
    }

    public static List<Equipment> defaults() {
        return List.of(barbell(), dumbbell());
    }
}
