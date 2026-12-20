package com.fitset.core.social.dto;

import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.social.domain.SharedWorkout;

public record SharedWorkoutDetailResponse(
        SharedWorkout shared, WorkoutDetailV2Response response, ExerciseMuscles exerciseMuscles) {}
