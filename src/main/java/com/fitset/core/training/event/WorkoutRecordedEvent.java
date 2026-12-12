package com.fitset.core.training.event;

import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.domain.WorkoutShare;

public record WorkoutRecordedEvent(Workout workout, String title, WorkoutShare share) {}
