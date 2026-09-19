package com.fitset.exercise.service;

import com.fitset.exercise.component.MuscleReader;
import com.fitset.exercise.domain.Muscle;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MuscleService {

    private final MuscleReader muscleReader;

    public List<Muscle> getMuscles() {
        return muscleReader.readAll();
    }

    public List<Muscle> getMuscles(Collection<UUID> muscleIds) {
        return muscleReader.readAllByIds(muscleIds);
    }
}
