package com.fitset.social.usecase;

import com.fitset.social.domain.Follow;
import com.fitset.social.domain.FollowedEvent;
import com.fitset.social.repository.FollowRepository;
import com.fitset.social.service.SocialUserService;
import com.fitset.user.service.UserProfileService;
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
