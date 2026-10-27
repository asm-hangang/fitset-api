package com.fitset.api.social.usecase;

import com.fitset.api.social.service.SocialUserService;
import com.fitset.core.domain.social.repository.FollowRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class DeleteFollowUseCase {

    private final FollowRepository followRepository;
    private final SocialUserService socialUserService;

    public record Input(
            UUID loginUserId,
            UUID userId
    ) {
    }

    public void execute(Input input) {
        socialUserService.verifyUserExists(input.userId());

        followRepository.deleteByFollowerIdAndFolloweeId(input.loginUserId(), input.userId());
    }
}
