package com.fitset.core.domain.social.feed;

import com.fitset.core.domain.common.BaseEntity;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.workout.Workout;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

@Entity
@Table(name = "feed")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Feed extends BaseEntity {

    private static final int MAX_CONTENT_LENGTH = 500;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "workout_id", nullable = false, unique = true)
    private UUID workoutId;

    @Column(length = 500)
    private @Nullable String content;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FeedVisibility visibility;

    @Column(name = "hide_weight", nullable = false)
    private boolean hideWeight;

    @Column(name = "hide_heart_rate", nullable = false)
    private boolean hideHeartRate;

    public Feed(Workout workout, @Nullable String content, FeedVisibility visibility, boolean hideWeight, boolean hideHeartRate) {
        verifyContentLength(content);
        this.userId = workout.getUserId();
        this.workoutId = workout.getId();
        this.content = content;
        this.visibility = visibility;
        this.hideWeight = hideWeight;
        this.hideHeartRate = hideHeartRate;
    }

    private static void verifyContentLength(@Nullable String content) {
        if (content != null && content.length() > MAX_CONTENT_LENGTH) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
    }

    public void verifyVisibleTo(UUID viewerId, boolean blocked) {
        if (blocked) {
            throw new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND);
        }
        if (!visibility.isVisibleTo(userId.equals(viewerId))) {
            throw new FitsetClientErrorException(ClientErrorCode.FEED_FORBIDDEN);
        }
    }

    public boolean isWeightHiddenFrom(UUID viewerId) {
        return hideWeight && !userId.equals(viewerId);
    }

    public boolean isHeartRateHiddenFrom(UUID viewerId) {
        return hideHeartRate && !userId.equals(viewerId);
    }
}
