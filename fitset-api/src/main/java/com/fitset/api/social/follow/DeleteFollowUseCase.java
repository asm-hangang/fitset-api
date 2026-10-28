package com.fitset.api.social.follow;

import com.fitset.core.domain.social.follow.FollowRepository;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class DeleteFollowUseCase {

    private final FollowRepository followRepository;
    private final UserProfileRepository userProfileRepository;

    public record Input(
            UUID loginUserId,
            UUID userId
    ) {
    }

    @Transactional
    public void execute(Input input) {
        userProfileRepository.verifyExistsByUserId(input.userId());

        followRepository.deleteByFollowerIdAndFolloweeId(input.loginUserId(), input.userId());
    }
}
