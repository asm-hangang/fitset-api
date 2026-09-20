package com.fitset.exercise.component;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.entity.MuscleEntity;
import com.fitset.exercise.repository.MuscleRepository;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MuscleReader {

    private final MuscleRepository muscleRepository;
    private final MediaUrlFactory mediaUrlFactory;

    public List<Muscle> readAll() {
        return toMuscles(muscleRepository.findAll());
    }

    public List<Muscle> readAllByIds(Collection<UUID> muscleIds) {
        Set<UUID> distinctIds = Set.copyOf(muscleIds);
        if (distinctIds.isEmpty()) {
            return List.of();
        }

        List<MuscleEntity> entities = muscleRepository.findAllByIdIn(distinctIds);
        if (entities.size() != distinctIds.size()) {
            throw new BusinessException(ErrorCode.MUSCLE_NOT_FOUND);
        }
        return toMuscles(entities);
    }

    private List<Muscle> toMuscles(List<MuscleEntity> entities) {
        return entities.stream()
                .map(entity -> new Muscle(entity.getId(), entity.getName(), entity.getDescription(),
                        mediaUrlFactory.url(entity.getThumbnailKey()), entity.getRecoveryHalfLifeHours()))
                .toList();
    }
}
