package com.fitset.exercise.equipment;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.exercise.equipment.domain.Equipment;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EquipmentReader {

    private final EquipmentRepository equipmentRepository;

    public List<Equipment> readAll() {
        return equipmentRepository.findAll();
    }

    public Equipment read(UUID equipmentId) {
        return equipmentRepository.findById(equipmentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.EQUIPMENT_NOT_FOUND));
    }

    public Map<UUID, Equipment> readAllByIds(Collection<UUID> equipmentIds) {
        Set<UUID> distinctIds = Set.copyOf(equipmentIds);
        if (distinctIds.isEmpty()) {
            return Map.of();
        }

        Map<UUID, Equipment> equipments = equipmentRepository.findAllByIdIn(distinctIds).stream()
                .collect(Collectors.toMap(Equipment::getId, Function.identity()));
        if (equipments.size() != distinctIds.size()) {
            throw new BusinessException(ErrorCode.EQUIPMENT_NOT_FOUND);
        }
        return equipments;
    }
}
