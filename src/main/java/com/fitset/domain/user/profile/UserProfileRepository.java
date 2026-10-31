package com.fitset.domain.user.profile;

import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetClientErrorException;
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

    default UserProfile getByUserId(UUID userId) {
        return findByUserId(userId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND));
    }

    default UserProfile getMyProfile(UUID loginUserId) {
        return findByUserId(loginUserId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.PROFILE_NOT_FOUND));
    }

    List<UserProfile> findAllByUserIdIn(Collection<UUID> userIds);

    @Query("""
            select p from UserProfile p
            where p.nickname.value like concat('%', :nickname, '%') and p.userId <> :excludedUserId
              and p.userId not in :unreachableUserIds
            order by p.nickname.value asc, p.id asc""")
    Slice<UserProfile> findPageByNicknameContaining(
            @Param("nickname") String nickname,
            @Param("excludedUserId") UUID excludedUserId,
            @Param("unreachableUserIds") Collection<UUID> unreachableUserIds,
            Pageable pageable
    );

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
