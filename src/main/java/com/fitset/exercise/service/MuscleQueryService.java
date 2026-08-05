package com.fitset.exercise.service;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.exercise.MediaUrlFactory;
import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.dto.MuscleResponse;
import com.fitset.exercise.repository.MuscleRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MuscleQueryService {

    private final MuscleRepository muscleRepository;
    private final MediaUrlFactory mediaUrlFactory;

    public List<MuscleResponse> getMuscles() {
        return muscleRepository.findAll().stream()
                .map(muscle -> MuscleResponse.from(muscle, mediaUrlFactory))
                .toList();
    }

    /** 요청한 id 중 하나라도 없으면 전체를 거부한다(부분 반영 방지). */
    public List<Muscle> getMuscleEntities(List<UUID> muscleIds) {
        List<Muscle> muscles = muscleRepository.findAllByIdIn(muscleIds);
        if (muscles.size() != muscleIds.size()) {
            throw new BusinessException(ErrorCode.MUSCLE_NOT_FOUND);
        }
        return muscles;
    }
}
