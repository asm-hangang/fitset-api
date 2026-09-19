package com.fitset.exercise.component;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.exercise.domain.Equipment;
import com.fitset.exercise.entity.EquipmentEntity;
import com.fitset.exercise.repository.EquipmentRepository;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EquipmentReader {

    private final EquipmentRepository equipmentRepository;
    private final MediaUrlFactory mediaUrlFactory;

    public List<Equipment> readAll() {
        return toEquipments(equipmentRepository.findAll());
    }

    public Equipment read(UUID equipmentId) {
        return equipmentRepository.findById(equipmentId)
                .map(this::toEquipment)
                .orElseThrow(() -> new BusinessException(ErrorCode.EQUIPMENT_NOT_FOUND));
    }

    public List<Equipment> readAllByIds(Collection<UUID> equipmentIds) {
        Set<UUID> distinctIds = Set.copyOf(equipmentIds);
        if (distinctIds.isEmpty()) {
            return List.of();
        }

        List<EquipmentEntity> entities = equipmentRepository.findAllByIdIn(distinctIds);
        if (entities.size() != distinctIds.size()) {
            throw new BusinessException(ErrorCode.EQUIPMENT_NOT_FOUND);
        }
        return toEquipments(entities);
    }

    private List<Equipment> toEquipments(List<EquipmentEntity> entities) {
        return entities.stream().map(this::toEquipment).toList();
    }

    private Equipment toEquipment(EquipmentEntity entity) {
        return new Equipment(entity.getId(), entity.getName(), entity.getDescription(),
                mediaUrlFactory.url(entity.getThumbnailKey()));
    }
}
