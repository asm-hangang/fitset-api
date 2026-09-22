package com.fitset.feed.repository;

import com.fitset.feed.domain.FeedComment;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface FeedCommentRepository extends Repository<FeedComment, UUID> {

    FeedComment save(FeedComment feedComment);
}
