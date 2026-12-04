package com.fitset.core.social.facade;

import com.fitset.core.social.service.FeedLikeService;
import com.fitset.core.user.service.ProfileService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class FeedLikeFacade {

    private final FeedLikeService feedLikeService;
    private final ProfileService profileService;

    @Transactional
    public void likeFeed(UUID loginUserId, UUID feedId) {
        profileService.verifyMyProfileExists(loginUserId);
        feedLikeService.likeFeed(loginUserId, feedId);
    }

    public void unlikeFeed(UUID loginUserId, UUID feedId) {
        feedLikeService.unlikeFeed(loginUserId, feedId);
    }
}
