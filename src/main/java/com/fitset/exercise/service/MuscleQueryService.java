package com.fitset.exercise.service;

import com.fitset.exercise.dto.MuscleListResponse;
import com.fitset.exercise.repository.MuscleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MuscleQueryService {

    private final MuscleRepository muscleRepository;

    public MuscleListResponse getMuscles() {
        return MuscleListResponse.from(muscleRepository.findAll());
    }
}
