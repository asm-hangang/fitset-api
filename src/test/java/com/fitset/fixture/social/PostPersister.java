package com.fitset.fixture.social;

import com.fitset.social.domain.Post;
import com.fitset.social.domain.PostComment;
import com.fitset.social.dto.CreatePostRequest;
import jakarta.persistence.EntityManager;
import java.util.UUID;

public final class PostPersister {

    private PostPersister() {}

    public static UUID persistPost(EntityManager em, UUID userId) {
        return persistPost(em, userId, PostFixture.CONTENT);
    }

    public static UUID persistPost(EntityManager em, UUID userId, String content) {
        Post post = new CreatePostRequest(content, null).toPost(userId);
        em.persist(post);
        em.flush();
        em.clear();

        return post.getId();
    }

    public static UUID persistComment(EntityManager em, UUID postId, UUID userId) {
        PostComment comment = PostFixture.commentRequest().addTo(em.find(Post.class, postId), userId);
        em.flush();
        em.clear();

        return comment.getId();
    }

    public static void persistLike(EntityManager em, UUID postId, UUID userId) {
        em.find(Post.class, postId).like(userId);
        em.flush();
        em.clear();
    }
}
