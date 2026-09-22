package com.fitset.feed.domain;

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
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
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
    private static final int RECENT_LIKER_LIMIT = 3;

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

    @OneToMany(mappedBy = "feed", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder asc")
    @BatchSize(size = 20)
    private final List<FeedMuscle> muscles = new ArrayList<>();

    @OneToMany(mappedBy = "feed", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("createdAt asc, id asc")
    @BatchSize(size = 20)
    private final List<FeedComment> comments = new ArrayList<>();

    @OneToMany(mappedBy = "feed", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("createdAt asc, id asc")
    @BatchSize(size = 20)
    private final List<FeedLike> likes = new ArrayList<>();

    public Feed(Workout workout, List<Muscle> primaryMuscles, List<Muscle> secondaryMuscles) {
        this.userId = workout.getUserId();
        this.workoutId = workout.getId();
        this.startedAt = workout.getStartedAt();
        this.activeDuration = workout.getActiveDuration();
        this.totalVolume = workout.totalVolume();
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

    public List<FeedMuscle> primaryMuscles() {
        return muscles.stream().filter(muscle -> muscle.getRole() == MuscleRole.PRIMARY).toList();
    }

    public List<FeedMuscle> secondaryMuscles() {
        return muscles.stream().filter(muscle -> muscle.getRole() == MuscleRole.SECONDARY).toList();
    }

    public FeedComment addComment(UUID userId, String content) {
        FeedComment comment = new FeedComment(this, userId, content);
        comments.add(comment);

        return comment;
    }

    public void removeComment(UUID commentId, UUID userId) {
        FeedComment comment = comments.stream()
                .filter(candidate -> commentId.equals(candidate.getId()))
                .findFirst()
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.COMMENT_NOT_FOUND));
        comment.verifyRemovableBy(userId);

        comments.remove(comment);
    }

    public void like(UUID userId) {
        if (!isLikedBy(userId)) {
            likes.add(new FeedLike(this, userId));
        }
    }

    public void unlike(UUID userId) {
        likes.removeIf(like -> like.getUserId().equals(userId));
    }

    public boolean isLikedBy(UUID userId) {
        return likes.stream().anyMatch(like -> like.getUserId().equals(userId));
    }

    public int likeCount() {
        return likes.size();
    }

    public int commentCount() {
        return comments.size();
    }

    public List<UUID> recentLikerUserIds() {
        return likes.reversed().stream().limit(RECENT_LIKER_LIMIT).map(FeedLike::getUserId).toList();
    }

    public Set<UUID> participantUserIds() {
        Set<UUID> userIds = new LinkedHashSet<>();
        userIds.add(userId);
        comments.forEach(comment -> userIds.add(comment.getUserId()));
        userIds.addAll(recentLikerUserIds());

        return userIds;
    }
}
