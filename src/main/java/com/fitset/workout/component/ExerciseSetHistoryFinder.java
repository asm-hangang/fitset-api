package com.fitset.workout.component;

import com.fitset.common.page.PageQuery;
import com.fitset.common.page.PageSlice;
import com.fitset.workout.domain.ExerciseSetHistory;
import com.fitset.workout.repository.WorkoutExerciseSetRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ExerciseSetHistoryFinder {

    private final WorkoutExerciseSetRepository workoutExerciseSetRepository;

    public PageSlice<ExerciseSetHistory> findPageOwnedBy(UUID userId, UUID exerciseId, PageQuery query) {
        return PageSlice.of(workoutExerciseSetRepository.findPageByUserIdAndExerciseId(
                userId, exerciseId, query.toPageRequest()));
    }
}
