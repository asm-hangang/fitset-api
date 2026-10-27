package com.fitset.api.social.usecase;

import com.fitset.api.social.service.SocialUserService;
import com.fitset.api.user.service.UserProfileService;
import com.fitset.core.domain.social.Follow;
import com.fitset.core.domain.social.FollowedEvent;
import com.fitset.core.domain.social.repository.FollowRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class CreateFollowUseCase {

    private final FollowRepository followRepository;
    private final SocialUserService socialUserService;
    private final UserProfileService userProfileService;
    private final ApplicationEventPublisher eventPublisher;

    public record Input(
            UUID loginUserId,
            UUID userId
    ) {
    }

    public void execute(Input input) {
        userProfileService.verifyProfileExists(input.loginUserId());
        socialUserService.getReachableProfile(input.loginUserId(), input.userId());
        if (followRepository.existsByFollowerIdAndFolloweeId(input.loginUserId(), input.userId())) {
            return;
        }

        Follow follow = followRepository.save(new Follow(input.loginUserId(), input.userId()));
        eventPublisher.publishEvent(new FollowedEvent(follow));
    }
}
