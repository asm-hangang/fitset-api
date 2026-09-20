package com.fitset.fixture.social;

import com.fitset.social.domain.Post;
import com.fitset.social.dto.CreateCommentRequest;
import com.fitset.social.dto.CreatePostRequest;
import java.util.UUID;

public final class PostFixture {

    public static final String CONTENT = "오늘 벤치 100kg 성공!";
    public static final String COMMENT_CONTENT = "축하해요!";

    private PostFixture() {}

    public static CreatePostRequest postRequest() {
        return postRequest(null);
    }

    public static CreatePostRequest postRequest(UUID workoutId) {
        return new CreatePostRequest(CONTENT, workoutId);
    }

    public static CreateCommentRequest commentRequest() {
        return new CreateCommentRequest(COMMENT_CONTENT);
    }

    public static Post post(UUID userId) {
        return postRequest().toPost(userId);
    }
}
