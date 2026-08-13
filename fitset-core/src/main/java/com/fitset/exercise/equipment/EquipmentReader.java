package com.fitset.exercise.equipment;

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

    // 종목이 참조하는 장비는 FK 가 보장하므로 존재 검증 없이 값만 채운다.
    public Map<UUID, Equipment> readAllByIds(Collection<UUID> equipmentIds) {
        Set<UUID> distinctIds = Set.copyOf(equipmentIds);
        if (distinctIds.isEmpty()) {
            return Map.of();
        }
        return equipmentRepository.findAllByIdIn(distinctIds).stream()
                .collect(Collectors.toMap(Equipment::getId, Function.identity()));
    }
}
