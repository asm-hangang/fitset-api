package com.fitset.social.usecase;

import com.fitset.social.domain.Block;
import com.fitset.social.repository.BlockRepository;
import com.fitset.social.repository.FollowRepository;
import com.fitset.social.service.SocialUserService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class CreateBlockUseCase {

    private final BlockRepository blockRepository;
    private final FollowRepository followRepository;
    private final SocialUserService socialUserService;

    public record Input(
            UUID loginUserId,
            UUID userId
    ) {
    }

    public void execute(Input input) {
        socialUserService.verifyUserExists(input.userId());
        if (blockRepository.existsByBlockerIdAndBlockedId(input.loginUserId(), input.userId())) {
            return;
        }

        blockRepository.save(new Block(input.loginUserId(), input.userId()));
        followRepository.deleteByFollowerIdAndFolloweeId(input.loginUserId(), input.userId());
        followRepository.deleteByFollowerIdAndFolloweeId(input.userId(), input.loginUserId());
    }
}
