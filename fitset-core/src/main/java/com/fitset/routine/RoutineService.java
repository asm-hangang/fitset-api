package com.fitset.routine;

import com.fitset.exercise.ExerciseReader;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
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
    public RoutineDetailResponse createRoutine(UUID loginUserId, RoutineCommitRequest request) {
        exerciseReader.verifyAllExist(request.exerciseIds());

        Routine routine = Routine.create(
                loginUserId,
                request.name(),
                Boolean.TRUE.equals(request.isAiGenerated()),
                request.exercises());
        routineWriter.append(routine);

        return RoutineDetailResponse.from(routine, exerciseReader.readAllByIds(request.exerciseIds()));
    }

    @Transactional
    public RoutineDetailResponse replaceRoutine(UUID loginUserId, UUID routineId, RoutineCommitRequest request) {
        Routine routine = routineReader.read(routineId);
        routine.verifyOwner(loginUserId);
        exerciseReader.verifyAllExist(request.exerciseIds());

        routine.replaceSnapshot(
                request.name(),
                Boolean.TRUE.equals(request.isAiGenerated()),
                request.exercises());
        routineWriter.flush();

        return RoutineDetailResponse.from(routine, exerciseReader.readAllByIds(request.exerciseIds()));
    }

    @Transactional
    public void deleteRoutine(UUID loginUserId, UUID routineId) {
        Routine routine = routineReader.read(routineId);
        routine.verifyOwner(loginUserId);

        routineWriter.remove(routine);
    }
}
