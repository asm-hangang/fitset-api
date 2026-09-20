package com.fitset.social.repository;

import com.fitset.social.domain.PostComment;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface PostCommentRepository extends Repository<PostComment, UUID> {

    PostComment save(PostComment postComment);
}
