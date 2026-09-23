package com.fitset.social.domain;

import static java.util.stream.Collectors.joining;

import com.fitset._common.domain.BaseEntity;
import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.domain.MuscleRole;
import com.fitset.workout.domain.Workout;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.BatchSize;

@Entity
@Table(name = "feed")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Feed extends BaseEntity {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "workout_id")
    private UUID workoutId;

    @Column(nullable = false)
    private String title;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "active_duration", nullable = false)
    private int activeDuration;

    @Column(name = "total_volume", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalVolume;

    @Column(name = "max_weight", precision = 6, scale = 2)
    private BigDecimal maxWeight;

    @Column(name = "exercise_count", nullable = false)
    private int exerciseCount;

    @Column(name = "set_count", nullable = false)
    private int setCount;

    @Column(length = 500)
    private String content;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FeedVisibility visibility;

    @Column(name = "hide_weight", nullable = false)
    private boolean hideWeight;

    @OneToMany(mappedBy = "feed", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder asc")
    @BatchSize(size = 20)
    private final List<FeedMuscle> muscles = new ArrayList<>();

    public Feed(
            Workout workout,
            List<Muscle> primaryMuscles,
            List<Muscle> secondaryMuscles,
            String content,
            FeedVisibility visibility,
            boolean hideWeight
    ) {
        this.userId = workout.getUserId();
        this.workoutId = workout.getId();
        this.startedAt = workout.getStartedAt();
        this.activeDuration = workout.getActiveDuration();
        this.totalVolume = workout.totalVolume();
        this.maxWeight = workout.maxWeight();
        this.exerciseCount = workout.getExercises().size();
        this.setCount = workout.setCount();
        this.content = content;
        this.visibility = visibility;
        this.hideWeight = hideWeight;
        this.title = titleOf(workout.getStartedAt(), primaryMuscles);
        primaryMuscles.forEach(muscle -> addMuscle(muscle, MuscleRole.PRIMARY));
        secondaryMuscles.forEach(muscle -> addMuscle(muscle, MuscleRole.SECONDARY));
    }

    private static String titleOf(Instant startedAt, List<Muscle> primaryMuscles) {
        ZonedDateTime started = startedAt.atZone(KST);
        String weekday = started.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.KOREAN);
        String timeOfDay = timeOfDayOf(started.getHour());
        if (primaryMuscles.isEmpty()) {
            return "%s %s 운동".formatted(weekday, timeOfDay);
        }

        return "%s %s %s 운동".formatted(
                weekday, timeOfDay, primaryMuscles.stream().map(Muscle::getName).collect(joining("·")));
    }

    private static String timeOfDayOf(int hour) {
        if (hour < 6) {
            return "새벽";
        }
        if (hour < 12) {
            return "아침";
        }
        if (hour < 18) {
            return "오후";
        }
        if (hour < 22) {
            return "저녁";
        }

        return "밤";
    }

    private void addMuscle(Muscle muscle, MuscleRole role) {
        muscles.add(new FeedMuscle(this, muscle, role, muscles.size()));
    }

    public void verifyOwner(UUID userId) {
        if (!this.userId.equals(userId)) {
            throw new FitsetClientErrorException(ClientErrorCode.FEED_FORBIDDEN);
        }
    }

    public void verifyVisibleTo(UUID viewerId, boolean follower, boolean blocked) {
        if (blocked) {
            throw new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND);
        }
        if (!visibility.isVisibleTo(userId.equals(viewerId), follower)) {
            throw new FitsetClientErrorException(ClientErrorCode.FEED_FORBIDDEN);
        }
    }

    public boolean isWeightHiddenFrom(UUID viewerId) {
        return hideWeight && !userId.equals(viewerId);
    }

    public List<FeedMuscle> primaryMuscles() {
        return muscles.stream().filter(muscle -> muscle.getRole() == MuscleRole.PRIMARY).toList();
    }

    public List<FeedMuscle> secondaryMuscles() {
        return muscles.stream().filter(muscle -> muscle.getRole() == MuscleRole.SECONDARY).toList();
    }
}
