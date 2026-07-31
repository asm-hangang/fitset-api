package com.fitset.exercise.domain.fixture;

import com.fitset.exercise.domain.Equipment;
import jakarta.persistence.EntityManager;
import java.util.List;

public final class EquipmentFixture {

    private EquipmentFixture() {}

    public static List<Equipment> persistDefaults(EntityManager em) {
        List<Equipment> equipments = List.of(Equipment.create("barbell", "바벨"), Equipment.create("dumbbell", "덤벨"));
        equipments.forEach(em::persist);
        em.flush();
        return equipments;
    }
}
