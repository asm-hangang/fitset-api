package com.fitset.user.avoidedmuscle;

import com.fitset.exercise.muscle.MuscleReader;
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
    private final MuscleReader muscleReader;

    public List<AvoidedMuscleResponse> getAvoidedMuscles(UUID userId) {
        List<UUID> muscleIds = userAvoidedMuscleReader.readMuscleIdsOwnedBy(userId);

        return toResponses(muscleIds);
    }

    @Transactional
    public List<AvoidedMuscleResponse> replaceAvoidedMuscles(UUID userId, AvoidedMuscleReplaceRequest request) {
        List<UUID> muscleIds = request.muscleIds().stream().distinct().toList();
        muscleReader.verifyAllExist(muscleIds);

        userAvoidedMuscleWriter.replaceAll(userId, muscleIds);

        return toResponses(muscleIds);
    }

    private List<AvoidedMuscleResponse> toResponses(List<UUID> muscleIds) {
        return muscleReader.readAllByIdsInOrder(muscleIds).stream()
                .map(AvoidedMuscleResponse::from)
                .toList();
    }
}
