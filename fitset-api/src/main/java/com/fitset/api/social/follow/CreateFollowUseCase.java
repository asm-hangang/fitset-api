package com.fitset.api.social.follow;

import com.fitset.api.social.member.service.UserReachabilityService;
import com.fitset.core.domain.social.follow.Follow;
import com.fitset.core.domain.social.follow.FollowRepository;
import com.fitset.core.domain.social.follow.FollowedEvent;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class CreateFollowUseCase {

    private final FollowRepository followRepository;
    private final UserReachabilityService userReachabilityService;
    private final UserProfileRepository userProfileRepository;
    private final ApplicationEventPublisher eventPublisher;

    public record Input(
            UUID loginUserId,
            UUID userId
    ) {
    }

    @Transactional
    public void execute(Input input) {
        userProfileRepository.verifyMyProfileExists(input.loginUserId());
        userReachabilityService.getReachableProfile(input.loginUserId(), input.userId());

        if (followRepository.existsByFollowerIdAndFolloweeId(input.loginUserId(), input.userId())) {
            return;
        }

        Follow follow = followRepository.save(new Follow(input.loginUserId(), input.userId()));
        eventPublisher.publishEvent(new FollowedEvent(follow));
    }
}
