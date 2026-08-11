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

        return muscleRepository.findAllByIdIn(muscleIds).stream()
                .map(AvoidedMuscleResponse::from)
                .toList();
    }

    @Transactional
    public List<AvoidedMuscleResponse> replaceAvoidedMuscles(UUID userId, AvoidedMuscleReplaceRequest request) {
        List<UUID> muscleIds = request.muscleIds().stream().distinct().toList();
        List<Muscle> muscles = findAllExisting(muscleIds);

        userAvoidedMuscleRepository.deleteAllByUserId(userId);
        userAvoidedMuscleRepository.saveAll(muscleIds.stream()
                .map(muscleId -> UserAvoidedMuscle.create(userId, muscleId))
                .toList());

        return muscles.stream().map(AvoidedMuscleResponse::from).toList();
    }

    /** 없는 근육이 기피로 저장되지 않도록, 교체 전에 요청받은 ID 가 모두 실재하는지 확인한다. */
    private List<Muscle> findAllExisting(List<UUID> muscleIds) {
        List<Muscle> muscles = muscleRepository.findAllByIdIn(muscleIds);
        if (muscles.size() != muscleIds.size()) {
            throw new BusinessException(ErrorCode.MUSCLE_NOT_FOUND);
        }
        return muscles;
    }
}
