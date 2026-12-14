package com.fitset.core.user.repository;

import com.fitset.core.user.domain.Nickname;
import com.fitset.core.user.domain.UserProfile;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserProfileRepository extends JpaRepository<UserProfile, UUID> {

    Optional<UserProfile> findByUserId(UUID userId);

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

    boolean existsByUserId(UUID userId);

    @Query(value = "select 1 from user_profile where user_id = :userId for share", nativeQuery = true)
    Optional<Integer> lockForWorkout(@Param("userId") UUID userId);

    @Query(value = "select 1 from user_profile where user_id = :userId for update", nativeQuery = true)
    Optional<Integer> lockForWithdrawal(@Param("userId") UUID userId);

    @Query("select p.userId from UserProfile p where p.nickname = :nickname")
    Optional<UUID> findOwnerIdByNickname(@Param("nickname") Nickname nickname);

    void deleteByUserId(UUID userId);
}
