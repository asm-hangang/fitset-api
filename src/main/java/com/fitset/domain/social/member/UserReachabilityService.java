package com.fitset.domain.social.member;

import com.fitset.domain.social.block.Block;
import com.fitset.domain.social.block.BlockRepository;
import com.fitset.domain.user.profile.UserProfile;
import com.fitset.domain.user.profile.UserProfileRepository;
import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetClientErrorException;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserReachabilityService {

    private final UserProfileRepository userProfileRepository;
    private final BlockRepository blockRepository;

    public UserProfile getReachableProfile(UUID loginUserId, UUID userId) {
        UserProfile profile = userProfileRepository.getByUserId(userId);
        if (blockRepository.existsBetween(loginUserId, userId)) {
            throw new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND);
        }

        return profile;
    }

    public List<UUID> findUnreachableUserIds(UUID loginUserId) {
        List<Block> blocks = blockRepository.findAllByBlockerIdOrBlockedId(loginUserId, loginUserId);

        return blocks.stream().map(block -> block.counterpartOf(loginUserId)).toList();
    }
}
