package com.fitset.exercise.service;

import com.fitset.exercise.domain.MediaAsset;
import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.dto.MuscleResponse;
import com.fitset.exercise.implement.MediaUrlFactory;
import com.fitset.exercise.implement.MuscleReader;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MuscleService {

    private final MuscleReader muscleReader;
    private final MediaUrlFactory mediaUrlFactory;

    public List<MuscleResponse> getMuscles() {
        return muscleReader.readAll().stream()
                .map(this::toResponse)
                .toList();
    }

    private MuscleResponse toResponse(Muscle muscle) {
        return MuscleResponse.from(muscle, mediaUrlFactory.url(MediaAsset.MUSCLE_THUMBNAIL, muscle.getSlug()));
    }
}
