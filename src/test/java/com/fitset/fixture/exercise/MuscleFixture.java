package com.fitset.fixture.exercise;

import com.fitset.exercise.muscle.domain.Muscle;
import java.util.List;

public final class MuscleFixture {

    private MuscleFixture() {}

    public static Muscle chest() {
        return Muscle.create("muscles/chest.webp", "가슴", "가슴 앞면을 덮는 대흉근.");
    }

    public static Muscle back() {
        return Muscle.create("muscles/back.webp", "등", "등 전체를 아우르는 근육.");
    }

    public static Muscle triceps() {
        return Muscle.create("muscles/triceps.webp", "삼두", "팔 뒤쪽 근육.");
    }

    public static List<Muscle> defaults() {
        return List.of(chest(), back());
    }
}
