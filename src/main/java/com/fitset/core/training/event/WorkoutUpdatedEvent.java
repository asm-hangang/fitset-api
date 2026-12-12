package com.fitset.core.training.event;

import java.util.UUID;

public record WorkoutUpdatedEvent(UUID workoutId, String title) {}
