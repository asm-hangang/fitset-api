package com.fitset.workout.service;

import com.fitset.exercise.component.ExerciseValidator;
import com.fitset.workout.component.PersonalRecordFinder;
import com.fitset.workout.domain.PersonalRecord;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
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
    private final ExerciseValidator exerciseValidator;

    /** 아직 그 종목을 해 본 적이 없으면 비어 있다. */
    public Optional<PersonalRecord> getPersonalRecord(UUID loginUserId, UUID exerciseId) {
        exerciseValidator.verifyAllExist(Set.of(exerciseId));

        return personalRecordFinder.findAllOwnedBy(loginUserId, Set.of(exerciseId)).stream().findFirst();
    }

    public List<PersonalRecord> getPersonalRecords(UUID loginUserId, Collection<UUID> exerciseIds) {
        return personalRecordFinder.findAllOwnedBy(loginUserId, exerciseIds);
    }
}
