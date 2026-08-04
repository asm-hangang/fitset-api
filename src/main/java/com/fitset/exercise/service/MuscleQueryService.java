package com.fitset.exercise.service;

import com.fitset.exercise.MediaUrlFactory;
import com.fitset.exercise.dto.MuscleResponse;
import com.fitset.exercise.repository.MuscleRepository;
import java.util.List;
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
}
