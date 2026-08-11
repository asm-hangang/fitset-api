package com.fitset.user.service;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.repository.MuscleRepository;
import com.fitset.user.domain.UserAvoidedMuscle;
import com.fitset.user.dto.AvoidedMuscleReplaceRequest;
import com.fitset.user.dto.AvoidedMuscleResponse;
import com.fitset.user.repository.UserAvoidedMuscleRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserAvoidedMuscleService {

    private final UserAvoidedMuscleRepository userAvoidedMuscleRepository;
    private final MuscleRepository muscleRepository;

    public List<AvoidedMuscleResponse> getAvoidedMuscles(UUID userId) {
        List<UUID> muscleIds = userAvoidedMuscleRepository.findAllByUserId(userId).stream()
                .map(UserAvoidedMuscle::getMuscleId)
                .toList();
        return toResponses(muscleIds);
    }

    @Transactional
    public List<AvoidedMuscleResponse> replaceAvoidedMuscles(UUID userId, AvoidedMuscleReplaceRequest request) {
        List<UUID> muscleIds = request.muscleIds().stream().distinct().toList();
        List<AvoidedMuscleResponse> responses = toResponses(muscleIds);

        userAvoidedMuscleRepository.deleteAllByUserId(userId);
        userAvoidedMuscleRepository.saveAll(muscleIds.stream()
                .map(muscleId -> UserAvoidedMuscle.create(userId, muscleId))
                .toList());

        return responses;
    }

    /** ID 하나라도 없으면 실패시켜, 존재 확인과 이름 조회를 한 번에 끝낸다. */
    private List<AvoidedMuscleResponse> toResponses(List<UUID> muscleIds) {
        if (muscleIds.isEmpty()) {
            return List.of();
        }
        List<Muscle> muscles = muscleRepository.findAllByIdIn(muscleIds);
        if (muscles.size() != muscleIds.size()) {
            throw new BusinessException(ErrorCode.MUSCLE_NOT_FOUND);
        }
        return muscles.stream().map(AvoidedMuscleResponse::from).toList();
    }
}
