package com.fitset.social.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.social.domain.Post;
import com.fitset.user.domain.UserProfile;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record PostSummaryResponse(
        UUID id,
        AuthorResponse author,
        String content,
        UUID workoutId,
        int likeCount,
        int commentCount,
        boolean likedByMe,
        Instant createdAt
) {

    public static List<PostSummaryResponse> ofAll(List<Post> posts, List<UserProfile> authors, UUID loginUserId) {
        Map<UUID, UserProfile> authorByUserId = authors.stream()
                .collect(toMap(UserProfile::getUserId, identity()));

        return posts.stream()
                .map(post -> of(post, authorByUserId.get(post.getUserId()), loginUserId))
                .toList();
    }

    static PostSummaryResponse of(Post post, UserProfile author, UUID loginUserId) {
        return new PostSummaryResponse(
                post.getId(),
                AuthorResponse.of(author),
                post.getContent(),
                post.getWorkoutId(),
                post.likeCount(),
                post.commentCount(),
                post.isLikedBy(loginUserId),
                post.getCreatedAt());
    }
}
