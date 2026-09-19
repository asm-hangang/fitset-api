package com.fitset.user.service;

import com.fitset.exercise.service.MuscleValidator;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserAvoidedMuscleService {

    private final UserAvoidedMuscleReader userAvoidedMuscleReader;
    private final UserAvoidedMuscleWriter userAvoidedMuscleWriter;
    private final MuscleValidator muscleValidator;

    public List<UUID> getAvoidedMuscleIds(UUID loginUserId) {
        return userAvoidedMuscleReader.readMuscleIdsOwnedBy(loginUserId);
    }

    @Transactional
    public void updateAvoidedMuscles(UUID loginUserId, List<UUID> muscleIds) {
        muscleValidator.verifyAllExist(muscleIds);

        userAvoidedMuscleWriter.replaceAll(loginUserId, muscleIds);
    }
}
