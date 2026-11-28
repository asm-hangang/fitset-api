package com.fitset.core.user.repository;

import com.fitset.core.user.domain.Nickname;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserProfileRepository extends JpaRepository<UserProfile, UUID> {

    Optional<UserProfile> findByUserId(UUID userId);

    default UserProfile getByUserId(UUID userId) {
        return findByUserId(userId).orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND));
    }

    default UserProfile getMyProfile(UUID loginUserId) {
        return findByUserId(loginUserId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.PROFILE_NOT_FOUND));
    }

    List<UserProfile> findAllByUserIdIn(Collection<UUID> userIds);

    @Query(
            """
            select p from UserProfile p
            where p.nickname.value like concat(:#{escape(#nickname)}, '%') escape :#{escapeCharacter()}
              and p.userId <> :excludedUserId
              and p.userId not in :unreachableUserIds
            order by p.nickname.value asc, p.id asc""")
    Slice<UserProfile> findPageByNicknameStartingWith(
            @Param("nickname") String nickname,
            @Param("excludedUserId") UUID excludedUserId,
            @Param("unreachableUserIds") Collection<UUID> unreachableUserIds,
            Pageable pageable);

    @Query(
            """
            select p from UserProfile p
            where p.userId not in :excludedUserIds
            order by p.followerCount desc, p.userId asc""")
    Slice<UserProfile> findRecommendedPage(
            @Param("excludedUserIds") Collection<UUID> excludedUserIds, Pageable pageable);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update UserProfile p set p.followerCount = p.followerCount + :delta where p.userId = :userId")
    void addFollowerCount(@Param("userId") UUID userId, @Param("delta") long delta);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(
            """
            update UserProfile p set p.followerCount = p.followerCount - 1
            where p.userId in (select f.followeeId from Follow f where f.followerId = :followerId)""")
    void subtractFollowerCountOfFolloweesOf(@Param("followerId") UUID followerId);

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

    boolean existsByUserId(UUID userId);

    boolean existsByNicknameAndUserIdNot(Nickname nickname, UUID userId);

    default void verifyNicknameNotTaken(Nickname nickname, UUID loginUserId) {
        if (existsByNicknameAndUserIdNot(nickname, loginUserId)) {
            throw new FitsetClientErrorException(ClientErrorCode.NICKNAME_DUPLICATED);
        }
    }

    default void verifyExistsByUserId(UUID userId) {
        if (!existsByUserId(userId)) {
            throw new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND);
        }
    }

    default void verifyMyProfileExists(UUID loginUserId) {
        if (!existsByUserId(loginUserId)) {
            throw new FitsetClientErrorException(ClientErrorCode.PROFILE_NOT_FOUND);
        }
    }

    default void verifyMyProfileNotExists(UUID loginUserId) {
        if (existsByUserId(loginUserId)) {
            throw new FitsetClientErrorException(ClientErrorCode.PROFILE_ALREADY_EXISTS);
        }
    }

    void deleteByUserId(UUID userId);
}
