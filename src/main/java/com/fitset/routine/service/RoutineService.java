package com.fitset.routine.service;

import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.service.ExerciseReader;
import com.fitset.routine.domain.Routine;
import com.fitset.routine.dto.RoutineCommitRequest;
import com.fitset.routine.dto.RoutineDetailResponse;
import com.fitset.routine.dto.RoutineSummaryResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

@Service
@Validated
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RoutineService {

    private final RoutineReader routineReader;
    private final RoutineWriter routineWriter;
    private final ExerciseReader exerciseReader;

    public List<RoutineSummaryResponse> getRoutines(UUID loginUserId) {
        return routineReader.readAllOwnedBy(loginUserId).stream()
                .map(RoutineSummaryResponse::from)
                .toList();
    }

    public RoutineDetailResponse getRoutine(UUID loginUserId, UUID routineId) {
        Routine routine = routineReader.read(routineId);
        routine.verifyOwner(loginUserId);

        return RoutineDetailResponse.from(routine, exerciseReader.readAllByIds(routine.exerciseIds()));
    }

    @Transactional
    public RoutineDetailResponse createRoutine(UUID loginUserId, @Valid RoutineCommitRequest request) {
        Map<UUID, Exercise> exercises = exerciseReader.readAllByIds(request.exerciseIds());

        Routine routine = Routine.create(loginUserId, request);
        routineWriter.append(routine);

        return RoutineDetailResponse.from(routine, exercises);
    }

    @Transactional
    public RoutineDetailResponse replaceRoutine(UUID loginUserId, UUID routineId, @Valid RoutineCommitRequest request) {
        Routine routine = routineReader.read(routineId);
        routine.verifyOwner(loginUserId);
        Map<UUID, Exercise> exercises = exerciseReader.readAllByIds(request.exerciseIds());

        routine.replaceSnapshot(request);
        routineWriter.flush();

        return RoutineDetailResponse.from(routine, exercises);
    }

    @Transactional
    public void deleteRoutine(UUID loginUserId, UUID routineId) {
        Routine routine = routineReader.read(routineId);
        routine.verifyOwner(loginUserId);

        routineWriter.remove(routine);
    }
}
