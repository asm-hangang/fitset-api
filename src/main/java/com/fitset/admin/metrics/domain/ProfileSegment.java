package com.fitset.admin.metrics.domain;

import com.fitset.core.user.domain.Gender;
import com.fitset.core.user.domain.Level;
import com.fitset.core.user.domain.WorkoutGoal;

public record ProfileSegment(
        Gender gender,
        Level level,
        WorkoutGoal workoutGoal,
        int birthYear,
        long userCount
) {
}
