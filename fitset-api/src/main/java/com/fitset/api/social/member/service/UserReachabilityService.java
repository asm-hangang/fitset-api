package com.fitset.api.social.member.service;

import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.social.block.Block;
import com.fitset.core.domain.social.block.BlockRepository;
import com.fitset.core.domain.user.profile.UserProfile;
import com.fitset.core.domain.user.profile.UserProfileRepository;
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
