package com.fitset.social.repository;

import com.fitset.social.domain.Post;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface PostRepository extends Repository<Post, UUID> {

    @Query("select p from Post p order by p.createdAt desc, p.id desc")
    Slice<Post> findFeedPage(Pageable pageable);

    Optional<Post> findById(UUID id);

    Post save(Post post);

    void delete(Post post);
}
