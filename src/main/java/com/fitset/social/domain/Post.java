package com.fitset.social.domain;

import com.fitset._common.domain.BaseEntity;
import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.BatchSize;

@Entity
@Table(name = "post")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Post extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "workout_id")
    private UUID workoutId;

    @Column(nullable = false, length = 1000)
    private String content;

    @OneToMany(mappedBy = "post", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("createdAt asc, id asc")
    @BatchSize(size = 20)
    private final List<PostComment> comments = new ArrayList<>();

    @OneToMany(mappedBy = "post", cascade = CascadeType.ALL, orphanRemoval = true)
    @BatchSize(size = 20)
    private final List<PostLike> likes = new ArrayList<>();

    public Post(UUID userId, UUID workoutId, String content) {
        this.userId = userId;
        this.workoutId = workoutId;
        this.content = content;
    }

    public void verifyOwner(UUID userId) {
        if (!this.userId.equals(userId)) {
            throw new FitsetClientErrorException(ClientErrorCode.POST_FORBIDDEN);
        }
    }

    public PostComment addComment(UUID userId, String content) {
        PostComment comment = new PostComment(this, userId, content);
        comments.add(comment);

        return comment;
    }

    public void removeComment(UUID commentId, UUID userId) {
        PostComment comment = comments.stream()
                .filter(candidate -> commentId.equals(candidate.getId()))
                .findFirst()
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.COMMENT_NOT_FOUND));
        comment.verifyRemovableBy(userId);

        comments.remove(comment);
    }

    public void like(UUID userId) {
        if (!isLikedBy(userId)) {
            likes.add(new PostLike(this, userId));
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

    public Set<UUID> participantUserIds() {
        Set<UUID> userIds = new HashSet<>();
        userIds.add(userId);
        comments.forEach(comment -> userIds.add(comment.getUserId()));

        return userIds;
    }
}
