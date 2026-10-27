package com.fitset.api.social.usecase;

import com.fitset.api.social.usecase.output.FollowUserOutput;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.social.repository.FollowRepository;
import com.fitset.core.domain.user.repository.UserProfileRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GetRecommendedUsersUseCase {

    private final FollowRepository followRepository;
    private final UserProfileRepository userProfileRepository;

    public record Input(
            UUID loginUserId,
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
        Slice<UUID> userIds = followRepository.findRecommendedUserIds(
                input.loginUserId(), PageQuery.of(input.page(), input.limit()).toPageRequest());

        return new Output(
                FollowUserOutput.ofAll(
                        userIds.getContent(),
                        userProfileRepository.findAllByUserIdIn(userIds.getContent()),
                        followRepository.countFollowersByUserIdIn(userIds.getContent()),
                        List.of()),
                userIds.hasNext());
    }
}
