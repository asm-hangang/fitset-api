package com.fitset.admin.domain;

import com.fitset.domain.user.profile.Gender;
import com.fitset.domain.user.profile.Level;
import com.fitset.domain.user.profile.WorkoutGoal;

public record ProfileSegment(
        Gender gender,
        Level level,
        WorkoutGoal workoutGoal,
        int birthYear,
        long userCount
) {
}
