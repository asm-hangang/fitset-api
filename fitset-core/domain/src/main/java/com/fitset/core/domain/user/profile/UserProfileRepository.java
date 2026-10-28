package com.fitset.core.domain.user.profile;

import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface UserProfileRepository extends Repository<UserProfile, UUID> {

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
            where p.nickname like concat('%', :nickname, '%') and p.userId <> :excludedUserId
              and p.userId not in (select b.blockedId from Block b where b.blockerId = :excludedUserId)
              and p.userId not in (select b.blockerId from Block b where b.blockedId = :excludedUserId)
            order by p.nickname asc, p.id asc""")
    Slice<UserProfile> findPageByNicknameContaining(
            @Param("nickname") String nickname,
            @Param("excludedUserId") UUID excludedUserId,
            Pageable pageable
    );

    boolean existsByUserId(UUID userId);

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

    UserProfile save(UserProfile userProfile);

    void deleteByUserId(UUID userId);
}
