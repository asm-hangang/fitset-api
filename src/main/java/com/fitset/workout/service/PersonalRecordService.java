package com.fitset.workout.service;

import com.fitset.workout.component.PersonalRecordFinder;
import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PersonalRecordService {

    private final PersonalRecordFinder personalRecordFinder;

    public Set<UUID> getPersonalRecordSetIds(UUID loginUserId, Collection<UUID> exerciseIds) {
        return personalRecordFinder.findRecordSetIdsOwnedBy(loginUserId, exerciseIds);
    }
}
