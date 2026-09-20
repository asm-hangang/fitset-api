package com.fitset.exercise.service;

import com.fitset.exercise.component.MediaUrlFactory;
import com.fitset.exercise.dto.MuscleResponse;
import com.fitset.exercise.repository.MuscleRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MuscleService {

    private final MuscleRepository muscleRepository;
    private final MediaUrlFactory mediaUrlFactory;

    public List<MuscleResponse> getMuscles() {
        return MuscleResponse.ofAll(muscleRepository.findAll(), mediaUrlFactory);
    }
}
