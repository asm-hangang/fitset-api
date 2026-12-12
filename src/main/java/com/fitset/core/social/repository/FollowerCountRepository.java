package com.fitset.core.social.repository;

import com.fitset.core.user.domain.UserProfile;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface FollowerCountRepository extends Repository<UserProfile, UUID> {
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update UserProfile p set p.followerCount = p.followerCount + :delta where p.userId = :userId")
    void addFollowerCount(@Param("userId") UUID userId, @Param("delta") long delta);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(
            """
            update UserProfile p set p.followerCount = p.followerCount - 1
            where p.userId in (select f.followeeId from Follow f where f.followerId = :followerId)""")
    void decrementForFolloweesOf(@Param("followerId") UUID followerId);

    @Modifying
    @Query(
            nativeQuery = true,
            value =
                    """
            update user_profile p
            left join (select followee_id, count(*) as follower_count from follow group by followee_id) f
              on f.followee_id = p.user_id
            set p.follower_count = coalesce(f.follower_count, 0)
            where p.follower_count <> coalesce(f.follower_count, 0)""")
    int reconcileFollowerCounts();
}
