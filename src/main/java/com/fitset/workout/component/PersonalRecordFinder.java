package com.fitset.workout.component;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.workout.entity.PersonalRecordEntity;
import com.fitset.workout.repository.PersonalRecordRepository;
import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PersonalRecordFinder {

    private final PersonalRecordRepository personalRecordRepository;

    public Set<UUID> findRecordSetIdsOwnedBy(UUID userId, Collection<UUID> exerciseIds) {
        Set<UUID> distinctIds = Set.copyOf(exerciseIds);
        if (distinctIds.isEmpty()) {
            return Set.of();
        }

        return personalRecordRepository.findByUserIdAndExerciseIdIn(userId, distinctIds).stream()
                .map(PersonalRecordEntity::getSetId)
                .collect(toUnmodifiableSet());
    }
}
