package com.fitset.core.social.domain;

import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.domain.WorkoutShare;
import com.fitset.global.common.BaseEntity;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.ColumnDefault;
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

    @Column(nullable = false, length = 200)
    private String title;

    @Column(length = 500)
    private @Nullable String content;

    @Embedded
    private FeedSharing sharing;

    @Getter(AccessLevel.NONE)
    @ColumnDefault("0")
    @Column(name = "like_count", nullable = false, insertable = false, updatable = false)
    private long likeCount;

    @Getter(AccessLevel.NONE)
    @ColumnDefault("0")
    @Column(name = "comment_count", nullable = false, insertable = false, updatable = false)
    private long commentCount;

    public static Feed of(Workout workout, String title, WorkoutShare share) {
        return new Feed(workout, title, share.content(), FeedSharing.from(share));
    }

    public Feed(Workout workout, String title, @Nullable String content, FeedSharing sharing) {
        verifyContentLength(content);
        this.userId = workout.getUserId();
        this.workoutId = workout.getId();
        this.title = title;
        this.content = blankToNull(content);
        this.sharing = sharing;
    }

    private static @Nullable String blankToNull(@Nullable String content) {
        return content != null && content.isBlank() ? null : content;
    }

    private static void verifyContentLength(@Nullable String content) {
        if (content != null && content.length() > MAX_CONTENT_LENGTH) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
    }

    public void retitle(String title) {
        this.title = title;
    }

    public void verifyVisibleTo(UUID viewerId, boolean blocked) {
        if (blocked) {
            throw new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND);
        }
        if (!sharing.isVisibleTo(userId.equals(viewerId))) {
            throw new FitsetClientErrorException(ClientErrorCode.FEED_FORBIDDEN);
        }
    }

    public FeedLike likeBy(UUID userId, boolean blocked) {
        verifyVisibleTo(userId, blocked);

        return new FeedLike(getId(), userId);
    }

    public FeedComment commentBy(UUID userId, boolean blocked, String content) {
        verifyVisibleTo(userId, blocked);

        return new FeedComment(getId(), userId, content);
    }

    public boolean isVisibleToFollowers() {
        return sharing.isVisibleTo(false);
    }

    public boolean isWeightHiddenFrom(UUID viewerId) {
        return sharing.isWeightHiddenFrom(userId.equals(viewerId));
    }

    public boolean isHeartRateHiddenFrom(UUID viewerId) {
        return sharing.isHeartRateHiddenFrom(userId.equals(viewerId));
    }
}
