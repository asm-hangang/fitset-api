package com.fitset.user.service;

import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.service.MuscleQueryService;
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
    private final MuscleQueryService muscleQueryService;

    public List<AvoidedMuscleResponse> getAvoidedMuscles(UUID userId) {
        return userAvoidedMuscleRepository.findAllByUserId(userId).stream()
                .map(AvoidedMuscleResponse::from)
                .toList();
    }

    // 다른 도메인이 기피 근육 원본(slug 등)을 필요로 할 때 쓰는 내부 조회.
    public List<UserAvoidedMuscle> getAvoidedMuscleEntities(UUID userId) {
        return userAvoidedMuscleRepository.findAllByUserId(userId);
    }

    @Transactional
    public List<AvoidedMuscleResponse> replaceAvoidedMuscles(UUID userId, AvoidedMuscleReplaceRequest request) {
        List<UUID> muscleIds = request.muscleIds().stream().distinct().toList();
        List<Muscle> muscles = muscleQueryService.getMuscleEntities(muscleIds);

        userAvoidedMuscleRepository.deleteAllByUserId(userId);
        List<UserAvoidedMuscle> replaced = muscles.stream()
                .map(muscle -> UserAvoidedMuscle.create(userId, muscle))
                .toList();
        userAvoidedMuscleRepository.saveAll(replaced);

        return replaced.stream().map(AvoidedMuscleResponse::from).toList();
    }
}
