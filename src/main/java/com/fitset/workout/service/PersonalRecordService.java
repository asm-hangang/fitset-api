package com.fitset.workout.service;

import com.fitset.exercise.domain.Exercise;
import com.fitset.workout.component.PersonalRecordFinder;
import com.fitset.workout.domain.PersonalRecord;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PersonalRecordService {

    private final PersonalRecordFinder personalRecordFinder;

    public List<PersonalRecord> getPersonalRecords(UUID loginUserId, Collection<Exercise> exercises) {
        return personalRecordFinder.findAllOwnedBy(loginUserId, exercises);
    }
}
