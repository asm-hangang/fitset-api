package com.fitset.exercise.service;

import com.fitset.common.response.ListResponse;
import com.fitset.exercise.MediaUrlFactory;
import com.fitset.exercise.dto.MuscleResponse;
import com.fitset.exercise.repository.MuscleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MuscleQueryService {

    private final MuscleRepository muscleRepository;
    private final MediaUrlFactory mediaUrlFactory;

    public ListResponse<MuscleResponse> getMuscles() {
        return ListResponse.of(muscleRepository.findAll().stream()
                .map(muscle -> MuscleResponse.from(muscle, mediaUrlFactory))
                .toList());
    }
}
