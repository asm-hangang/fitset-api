package com.fitset.exercise.muscle;

import com.fitset.exercise.MediaUrlFactory;
import com.fitset.exercise.muscle.domain.Muscle;
import com.fitset.exercise.muscle.dto.MuscleResponse;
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
        return MuscleResponse.from(muscle, mediaUrlFactory.url(muscle.getThumbnailKey()));
    }
}
