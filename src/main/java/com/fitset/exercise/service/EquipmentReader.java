package com.fitset.exercise.service;

import com.fitset.common.Implement;
import com.fitset.exercise.domain.Equipment;
import com.fitset.exercise.repository.EquipmentRepository;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;

@Implement
@RequiredArgsConstructor
public class EquipmentReader {

    private final EquipmentRepository equipmentRepository;

    public List<Equipment> readAll() {
        return equipmentRepository.findAll();
    }

    public Map<UUID, Equipment> readAllByIds(Collection<UUID> equipmentIds) {
        Set<UUID> distinctIds = Set.copyOf(equipmentIds);
        if (distinctIds.isEmpty()) {
            return Map.of();
        }
        return equipmentRepository.findAllByIdIn(distinctIds).stream()
                .collect(Collectors.toMap(Equipment::getId, Function.identity()));
    }
}
