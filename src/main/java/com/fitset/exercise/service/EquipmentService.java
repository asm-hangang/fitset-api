package com.fitset.exercise.service;

import com.fitset.exercise.component.EquipmentReader;
import com.fitset.exercise.domain.Equipment;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EquipmentService {

    private final EquipmentReader equipmentReader;

    public List<Equipment> getEquipments() {
        return equipmentReader.readAll();
    }

    public List<Equipment> getEquipments(Collection<UUID> equipmentIds) {
        return equipmentReader.readAllByIds(equipmentIds);
    }

    public Equipment getEquipment(UUID equipmentId) {
        return equipmentReader.read(equipmentId);
    }
}
