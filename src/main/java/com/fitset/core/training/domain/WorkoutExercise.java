package com.fitset.core.training.domain;

import com.fitset.core.exercise.domain.ExerciseType;
import com.fitset.global.common.BaseEntity;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.BatchSize;
import org.jspecify.annotations.Nullable;

@Entity
@Table(name = "workout_exercise")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkoutExercise extends BaseEntity {

    private static final int MAX_SETS = 100;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workout_id", nullable = false)
    @Getter(AccessLevel.PACKAGE)
    private Workout workout;

    @Column(name = "exercise_id", nullable = false)
    private UUID exerciseId;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @OneToMany(mappedBy = "workoutExercise", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder asc")
    @BatchSize(size = 100)
    private final List<WorkoutExerciseSet> sets = new ArrayList<>();

    public record SetSpec(@Nullable BigDecimal weight, @Nullable Integer reps, @Nullable Integer duration, int rest) {}

    public record Spec(UUID exerciseId, ExerciseType exerciseType, List<SetSpec> sets) {
        public Spec {
            if (sets.isEmpty() || sets.size() > MAX_SETS) {
                throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
            }
            sets = List.copyOf(sets);
        }
    }

    WorkoutExercise(Workout workout, Spec spec, int sortOrder) {
        this.workout = workout;
        this.exerciseId = spec.exerciseId();
        this.sortOrder = sortOrder;
        for (SetSpec set : spec.sets()) {
            sets.add(new WorkoutExerciseSet(
                    this, sets.size(), spec.exerciseType(), set.weight(), set.reps(), set.duration(), set.rest()));
        }
    }

    public List<WorkoutExerciseSet> getSets() {
        return Collections.unmodifiableList(sets);
    }
}
