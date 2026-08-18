package com.fitset.user.service;

import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.implement.MuscleReader;
import com.fitset.user.dto.AvoidedMuscleReplaceRequest;
import com.fitset.user.dto.AvoidedMuscleResponse;
import com.fitset.user.implement.UserAvoidedMuscleReader;
import com.fitset.user.implement.UserAvoidedMuscleWriter;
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

        return toResponses(muscleReader.readAllByIdsInOrder(muscleIds));
    }

    @Transactional
    public List<AvoidedMuscleResponse> replaceAvoidedMuscles(UUID userId, AvoidedMuscleReplaceRequest request) {
        List<UUID> muscleIds = request.muscleIds().stream().distinct().toList();
        List<Muscle> muscles = muscleReader.readAllByIdsInOrder(muscleIds);

        userAvoidedMuscleWriter.replaceAll(userId, muscleIds);

        return toResponses(muscles);
    }

    private List<AvoidedMuscleResponse> toResponses(List<Muscle> muscles) {
        return muscles.stream()
                .map(AvoidedMuscleResponse::from)
                .toList();
    }
}
