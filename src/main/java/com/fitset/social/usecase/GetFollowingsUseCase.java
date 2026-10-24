package com.fitset.social.usecase;

import com.fitset._common.dto.PageQuery;
import com.fitset.social.domain.Follow;
import com.fitset.social.repository.FollowRepository;
import com.fitset.social.service.SocialUserService;
import com.fitset.social.usecase.output.FollowUserOutput;
import com.fitset.user.repository.UserProfileRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GetFollowingsUseCase {

    private final FollowRepository followRepository;
    private final UserProfileRepository userProfileRepository;
    private final SocialUserService socialUserService;

    public record Input(
            UUID loginUserId,
            UUID userId,
            int page,
            int limit
    ) {
    }

    public record Output(
            List<FollowUserOutput> items,
            boolean hasNext
    ) {
    }

    public Output execute(Input input) {
        socialUserService.verifyUserExists(input.userId());
        Slice<Follow> follows = followRepository.findFollowingPage(
                input.userId(), PageQuery.of(input.page(), input.limit()).toPageRequest());
        List<UUID> followeeIds = follows.getContent().stream().map(Follow::getFolloweeId).toList();

        return new Output(
                FollowUserOutput.ofAll(
                        followeeIds,
                        userProfileRepository.findAllByUserIdIn(followeeIds),
                        followRepository.countFollowersByUserIdIn(followeeIds),
                        followRepository.findFolloweeIdsFollowedBy(input.loginUserId(), followeeIds)),
                follows.hasNext());
    }
}
