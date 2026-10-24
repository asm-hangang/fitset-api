package com.fitset.social.usecase;

import com.fitset.social.repository.FollowRepository;
import com.fitset.social.service.SocialUserService;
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
