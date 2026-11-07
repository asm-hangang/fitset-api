package com.fitset.domain.social.feed.domain;

import com.fitset.domain.training.workout.domain.WorkoutShare;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class FeedSharing {

    private static final boolean DEFAULT_HIDE_WEIGHT = false;
    private static final boolean DEFAULT_HIDE_HEART_RATE = true;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FeedVisibility visibility;

    @Column(name = "hide_weight", nullable = false)
    private boolean hideWeight;

    @Column(name = "hide_heart_rate", nullable = false)
    private boolean hideHeartRate;

    public FeedSharing(FeedVisibility visibility, @Nullable Boolean hideWeight, @Nullable Boolean hideHeartRate) {
        this.visibility = visibility;
        this.hideWeight = hideWeight == null ? DEFAULT_HIDE_WEIGHT : hideWeight;
        this.hideHeartRate = hideHeartRate == null ? DEFAULT_HIDE_HEART_RATE : hideHeartRate;
    }

    public static FeedSharing from(WorkoutShare share) {
        FeedVisibility visibility = share.publiclyVisible() ? FeedVisibility.PUBLIC : FeedVisibility.PRIVATE;

        return new FeedSharing(visibility, share.hideWeight(), share.hideHeartRate());
    }

    public boolean isVisibleTo(boolean owner) {
        return visibility.isVisibleTo(owner);
    }

    public boolean isWeightHiddenFrom(boolean owner) {
        return hideWeight && !owner;
    }

    public boolean isHeartRateHiddenFrom(boolean owner) {
        return hideHeartRate && !owner;
    }
}
