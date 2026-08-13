package com.fitset.fixture.exercise;

import com.fitset.exercise.muscle.Muscle;
import java.util.List;

public final class MuscleFixture {

    private MuscleFixture() {}

    public static Muscle chest() {
        return Muscle.create("chest", "가슴");
    }

    public static Muscle back() {
        return Muscle.create("back", "등");
    }

    public static Muscle triceps() {
        return Muscle.create("triceps", "삼두");
    }

    public static List<Muscle> defaults() {
        return List.of(chest(), back());
    }
}
