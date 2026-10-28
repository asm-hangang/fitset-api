package com.fitset.api.social.usecase;

import com.fitset.core.domain.social.Block;
import com.fitset.core.domain.social.repository.BlockRepository;
import com.fitset.core.domain.social.repository.FollowRepository;
import com.fitset.core.domain.user.repository.UserProfileRepository;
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
    private final UserProfileRepository userProfileRepository;

    public record Input(
            UUID loginUserId,
            UUID userId
    ) {
    }

    public void execute(Input input) {
        userProfileRepository.verifyExistsByUserId(input.userId());
        if (blockRepository.existsByBlockerIdAndBlockedId(input.loginUserId(), input.userId())) {
            return;
        }

        blockRepository.save(new Block(input.loginUserId(), input.userId()));
        followRepository.deleteByFollowerIdAndFolloweeId(input.loginUserId(), input.userId());
        followRepository.deleteByFollowerIdAndFolloweeId(input.userId(), input.loginUserId());
    }
}
