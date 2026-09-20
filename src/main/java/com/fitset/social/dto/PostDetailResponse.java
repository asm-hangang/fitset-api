package com.fitset.social.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.social.domain.Post;
import com.fitset.social.domain.PostComment;
import com.fitset.user.domain.UserProfile;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record PostDetailResponse(
        UUID id,
        AuthorResponse author,
        String content,
        UUID workoutId,
        int likeCount,
        boolean likedByMe,
        List<InnerCommentResponse> comments,
        Instant createdAt
) {

    public static PostDetailResponse of(Post post, List<UserProfile> participants, UUID loginUserId) {
        Map<UUID, UserProfile> profileByUserId = participants.stream()
                .collect(toMap(UserProfile::getUserId, identity()));

        return new PostDetailResponse(
                post.getId(),
                AuthorResponse.of(profileByUserId.get(post.getUserId())),
                post.getContent(),
                post.getWorkoutId(),
                post.likeCount(),
                post.isLikedBy(loginUserId),
                post.getComments().stream()
                        .map(comment -> InnerCommentResponse.of(
                                comment, profileByUserId.get(comment.getUserId())))
                        .toList(),
                post.getCreatedAt());
    }

    public record InnerCommentResponse(
            UUID id,
            AuthorResponse author,
            String content,
            Instant createdAt
    ) {

        static InnerCommentResponse of(PostComment comment, UserProfile author) {
            return new InnerCommentResponse(
                    comment.getId(), AuthorResponse.of(author), comment.getContent(), comment.getCreatedAt());
        }
    }
}
